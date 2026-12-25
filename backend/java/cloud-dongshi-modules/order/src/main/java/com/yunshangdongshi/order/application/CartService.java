package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.infrastructure.idempotency.IdempotencyService;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.domain.CartItemRecord;
import com.yunshangdongshi.order.domain.CartItemView;
import com.yunshangdongshi.order.persistence.CartMapper;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class CartService {
    private final CartMapper mapper;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final IdempotencyService idempotencyService;

    public CartService(
            CartMapper mapper,
            ProductService productService,
            InventoryService inventoryService,
            IdempotencyService idempotencyService
    ) {
        this.mapper = mapper;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.idempotencyService = idempotencyService;
    }

    public List<CartItemView> list(long userId, long villageId) {
        return mapper.list(userId, villageId).stream().map(this::toView).toList();
    }

    public List<CartItemView> selectedForCheckout(long userId, long villageId) {
        return mapper.selected(userId, villageId).stream().map(this::toView).toList();
    }

    @Transactional
    public void add(long userId, long villageId, long productId, int quantity) {
        ProductRecord product = productService.getForOrder(productId);
        if (!"ON_SALE".equals(product.getStatus()) || product.getVillageId() != villageId) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品不可加入当前村购物车");
        }
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "数量不合法");
        }
        mapper.add(userId, villageId, productId, quantity, product.getSalePrice());
    }

    @Transactional
    public CartItemView updateItem(long userId, long itemId, Integer quantity, Boolean selected) {
        if (quantity == null && selected == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "没有需要更新的购物车字段");
        }
        CartItemRecord item = requireOwned(userId, itemId);
        if (quantity != null) {
            if (quantity <= 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "数量不合法");
            }
            mapper.updateQuantity(itemId, userId, quantity);
        }
        if (selected != null) {
            if (selected) {
                CartItemView view = toView(requireOwned(userId, itemId));
                if (!view.isValid()) {
                    throw new BusinessException(ErrorCode.CONFLICT, "失效商品不可选择结算：" + view.getInvalidReason());
                }
            }
            mapper.updateSelected(itemId, userId, selected);
        }
        return toView(requireOwned(userId, itemId));
    }

    @Transactional
    public void selectAll(long userId, long villageId, boolean selected) {
        mapper.setAllSelected(userId, villageId, false);
        if (!selected) {
            return;
        }
        for (CartItemRecord item : mapper.list(userId, villageId)) {
            if (toView(item).isValid()) {
                mapper.updateSelected(item.getId(), userId, true);
            }
        }
    }

    @Transactional
    public void deleteMany(long userId, List<Long> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要删除的购物车商品");
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long itemId : itemIds) {
            if (itemId == null || !uniqueIds.add(itemId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "购物车条目编号不合法");
            }
        }
        for (Long itemId : uniqueIds) {
            requireOwned(userId, itemId);
        }
        for (Long itemId : uniqueIds) {
            mapper.delete(itemId, userId);
        }
    }

    @Transactional
    public void delete(long userId, long itemId) {
        if (mapper.delete(itemId, userId) != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
    }

    public MergeResult merge(
            long userId,
            String idempotencyKey,
            List<MergeItem> items
    ) {
        List<NormalizedMergeItem> normalized = normalizeMergeItems(items);
        String payload = canonicalPayload(normalized);
        idempotencyService.executeOnce(
                "CART", userId, "MERGE", idempotencyKey, payload,
                () -> mergeItems(userId, normalized)
        );
        List<Long> villageIds = normalized.stream()
                .map(NormalizedMergeItem::villageId)
                .distinct()
                .toList();
        return new MergeResult(normalized.size(), villageIds);
    }

    public void clearSelected(long userId, long villageId) {
        mapper.clearSelected(userId, villageId);
    }

    private void mergeItems(long userId, List<NormalizedMergeItem> items) {
        for (NormalizedMergeItem item : items) {
            ProductRecord product = productService.getForOrder(item.productId());
            if (product.getVillageId() == null || product.getVillageId() != item.villageId()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "合并购物车商品不属于指定村庄");
            }
            BigDecimal addedPrice = item.addedPrice() == null
                    ? product.getSalePrice()
                    : item.addedPrice();
            mapper.add(
                    userId, item.villageId(), item.productId(), item.quantity(), addedPrice
            );
        }
    }

    private List<NormalizedMergeItem> normalizeMergeItems(List<MergeItem> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "待合并购物车不能为空");
        }
        Map<String, NormalizedMergeItem> normalized = new TreeMap<>();
        for (MergeItem item : items) {
            if (item == null || item.villageId() == null || item.productId() == null
                    || item.quantity() == null || item.quantity() <= 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "待合并购物车条目不合法");
            }
            BigDecimal addedPrice = normalizeAddedPrice(item.addedPrice());
            String key = item.villageId() + ":" + item.productId();
            NormalizedMergeItem existing = normalized.get(key);
            if (existing == null) {
                normalized.put(key, new NormalizedMergeItem(
                        item.villageId(), item.productId(), item.quantity(), addedPrice
                ));
                continue;
            }
            long combined = (long) existing.quantity() + item.quantity();
            if (combined > Integer.MAX_VALUE) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "合并数量过大");
            }
            normalized.put(key, new NormalizedMergeItem(
                    existing.villageId(),
                    existing.productId(),
                    (int) combined,
                    existing.addedPrice() == null ? addedPrice : existing.addedPrice()
            ));
        }
        return new ArrayList<>(normalized.values());
    }

    private BigDecimal normalizeAddedPrice(BigDecimal price) {
        if (price == null) {
            return null;
        }
        if (price.signum() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "加入时价格不合法");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private String canonicalPayload(List<NormalizedMergeItem> items) {
        return items.stream()
                .map(item -> String.join(":",
                        String.valueOf(item.villageId()),
                        String.valueOf(item.productId()),
                        String.valueOf(item.quantity()),
                        item.addedPrice() == null ? "" : item.addedPrice().toPlainString()
                ))
                .collect(Collectors.joining("|"));
    }

    private CartItemView toView(CartItemRecord item) {
        CartItemView view = new CartItemView();
        view.setId(item.getId());
        view.setUserId(item.getUserId());
        view.setVillageId(item.getVillageId());
        view.setProductId(item.getProductId());
        view.setQuantity(item.getQuantity());
        view.setSelected(item.isSelected());
        view.setPriceChangeType("NONE");
        view.setValid(true);
        try {
            ProductRecord product = productService.getForOrder(item.getProductId());
            view.setProductName(product.getName());
            view.setProductStatus(product.getStatus());
            view.setCurrentPrice(product.getSalePrice());
            view.setPurchaseLimit(product.getPurchaseLimit());
            view.setAvailableQuantity(inventoryService.availableQuantity(
                    item.getVillageId(), item.getProductId()
            ));
            BigDecimal addedPrice = item.getAddedPrice() == null
                    ? product.getSalePrice()
                    : item.getAddedPrice();
            view.setAddedPrice(addedPrice);
            if (product.getSalePrice() != null && addedPrice != null) {
                BigDecimal difference = product.getSalePrice().subtract(addedPrice);
                view.setPriceDifference(difference);
                view.setSubtotal(product.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                if (difference.signum() > 0) {
                    view.setPriceChangeType("INCREASED");
                } else if (difference.signum() < 0) {
                    view.setPriceChangeType("DECREASED");
                }
            }
            applyAvailability(
                    view, product, item.getVillageId(), item.getQuantity(), view.getAvailableQuantity()
            );
        } catch (BusinessException exception) {
            if (exception.errorCode() != ErrorCode.NOT_FOUND) {
                throw exception;
            }
            markInvalid(view, "PRODUCT_NOT_FOUND", "商品不存在或已删除");
            view.setAvailableQuantity(0);
        }
        return view;
    }

    private void applyAvailability(
            CartItemView view,
            ProductRecord product,
            long villageId,
            int quantity,
            int availableQuantity
    ) {
        if (product.getVillageId() == null || product.getVillageId() != villageId) {
            markInvalid(view, "VILLAGE_MISMATCH", "商品不属于当前村庄");
        } else if (!"ON_SALE".equals(product.getStatus())) {
            markInvalid(view, "PRODUCT_UNAVAILABLE", "商品已下架或当前不可售");
        } else if (availableQuantity == 0) {
            markInvalid(view, "SOLD_OUT", "商品已售罄");
        } else if (quantity > availableQuantity) {
            markInvalid(view, "INSUFFICIENT_STOCK", "库存不足，当前可用 " + availableQuantity + " 件");
        } else if (product.getPurchaseLimit() != null && quantity > product.getPurchaseLimit()) {
            markInvalid(
                    view, "PURCHASE_LIMIT_EXCEEDED",
                    "超过限购数量，每单最多 " + product.getPurchaseLimit() + " 件"
            );
        }
    }

    private void markInvalid(CartItemView view, String code, String reason) {
        view.setValid(false);
        view.setInvalidCode(code);
        view.setInvalidReason(reason);
    }

    private CartItemRecord requireOwned(long userId, long itemId) {
        CartItemRecord item = mapper.selectOwned(itemId, userId);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return item;
    }

    public record MergeItem(
            Long villageId,
            Long productId,
            Integer quantity,
            BigDecimal addedPrice
    ) {
    }

    public record MergeResult(int mergedItems, List<Long> villageIds) {
    }

    private record NormalizedMergeItem(
            long villageId,
            long productId,
            int quantity,
            BigDecimal addedPrice
    ) {
    }
}
