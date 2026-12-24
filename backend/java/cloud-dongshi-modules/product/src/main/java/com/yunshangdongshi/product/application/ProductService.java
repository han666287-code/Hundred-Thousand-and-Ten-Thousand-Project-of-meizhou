package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductMediaRecord;
import com.yunshangdongshi.product.domain.ProductQualificationRecord;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import com.yunshangdongshi.product.persistence.ProductAssetMapper;
import com.yunshangdongshi.product.persistence.ProductDictionaryMapper;
import com.yunshangdongshi.product.persistence.ProductMapper;
import com.yunshangdongshi.system.application.FileService;
import com.yunshangdongshi.system.application.SensitiveWordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductMapper mapper;
    private final ProductAssetMapper assetMapper;
    private final PermissionService permissionService;
    private final ProductDictionaryMapper dictionaryMapper;
    private final SensitiveWordService sensitiveWordService;
    private final FileService fileService;

    public ProductService(
            ProductMapper mapper,
            ProductAssetMapper assetMapper,
            PermissionService permissionService,
            ProductDictionaryMapper dictionaryMapper,
            SensitiveWordService sensitiveWordService,
            FileService fileService
    ) {
        this.mapper = mapper;
        this.assetMapper = assetMapper;
        this.permissionService = permissionService;
        this.dictionaryMapper = dictionaryMapper;
        this.sensitiveWordService = sensitiveWordService;
        this.fileService = fileService;
    }

    public List<ProductRecord> listOnSale(long villageId) {
        List<ProductRecord> products = mapper.selectOnSale(villageId);
        for (ProductRecord product : products) {
            product.setTagIds(mapper.selectTagIds(product.getId()));
            product.setMediaFileNos(assetMapper.listMedia(product.getId()).stream()
                    .map(ProductMediaRecord::getFileNo)
                    .toList());
        }
        return products;
    }

    public ProductRecord getForOrder(long productId) {
        ProductRecord product = mapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return product;
    }

    @Transactional
    public ProductRecord create(long userId, ProductRecord input) {
        permissionService.requireAccess(userId, "product:manage", null, input.getVillageId(), null);
        validateProduct(input);
        input.setProductNo("PRD-" + UUID.randomUUID());
        input.setCreatedBy(userId);
        mapper.insert(input);
        if (input.getTagIds() != null) {
            for (Long tagId : input.getTagIds()) {
                mapper.insertTagRelation(input.getId(), tagId);
            }
        }
        return input;
    }

    @Transactional
    public void publish(long userId, long productId) {
        ProductRecord product = getForOrder(productId);
        permissionService.requireAccess(
                userId, "product:manage", null, product.getVillageId(), null
        );
        validateProduct(product);
        String text = String.join(" ",
                product.getName() == null ? "" : product.getName(),
                product.getSubtitle() == null ? "" : product.getSubtitle(),
                product.getDescription() == null ? "" : product.getDescription());
        String scanResult = sensitiveWordService.evaluate(text);
        if ("BLOCKED".equals(scanResult)) {
            mapper.updateStatus(productId, "REJECTED");
            throw new BusinessException(ErrorCode.CONFLICT, "商品包含明确违规内容");
        }
        if ("SUSPICIOUS".equals(scanResult)) {
            mapper.updateStatus(productId, "PENDING_REVIEW");
            return;
        }
        if (assetMapper.countMedia(productId) == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品至少需要一张图片才能发布");
        }
        mapper.updateStatus(productId, "ON_SALE");
    }

    @Transactional
    public void favorite(long userId, long productId) {
        ProductRecord product = getForOrder(productId);
        if (!"ON_SALE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前不可收藏购买");
        }
        mapper.favorite(userId, productId);
    }

    @Transactional
    public List<ProductMediaRecord> replaceMedia(long userId, long productId, List<String> fileNos) {
        ProductRecord product = getForOrder(productId);
        permissionService.requireAccess(userId, "product:manage", null, product.getVillageId(), null);
        List<String> files = fileNos == null ? List.of() : fileNos;
        Set<String> unique = new HashSet<>();
        for (String fileNo : files) {
            if (fileNo == null || fileNo.isBlank() || !unique.add(fileNo)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "商品图片不合法");
            }
        }
        for (String fileNo : files) {
            fileService.requireOwnedImage(userId, fileNo);
        }
        assetMapper.deleteMedia(productId);
        for (int index = 0; index < files.size(); index++) {
            assetMapper.insertMedia(productId, files.get(index), index, userId);
        }
        return assetMapper.listMedia(productId);
    }

    public List<ProductMediaRecord> listMedia(long productId) {
        getForOrder(productId);
        return assetMapper.listMedia(productId);
    }

    @Transactional
    public ProductQualificationRecord submitQualification(
            long userId,
            long productId,
            String qualificationName,
            String fileNo
    ) {
        ProductRecord product = getForOrder(productId);
        permissionService.requireAccess(userId, "product:manage", null, product.getVillageId(), null);
        if (qualificationName == null || qualificationName.isBlank() || qualificationName.trim().length() > 200) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "资质名称不合法");
        }
        if (fileNo == null || fileNo.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "资质文件编号不能为空");
        }
        var metadata = fileService.requireOwnedActiveFile(userId, fileNo);
        String mime = metadata.getMimeType();
        if (mime == null || !(mime.startsWith("image/") || "application/pdf".equals(mime))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "资质文件必须为图片或 PDF");
        }
        ProductQualificationRecord record = new ProductQualificationRecord();
        record.setProductId(productId);
        record.setVillageId(product.getVillageId());
        record.setQualificationName(qualificationName.trim());
        record.setFileNo(fileNo.trim());
        record.setSubmittedBy(userId);
        assetMapper.insertQualification(record);
        return assetMapper.selectQualification(record.getId());
    }

    public List<ProductQualificationRecord> listApprovedQualifications(long productId) {
        getForOrder(productId);
        return assetMapper.listQualifications(productId, "APPROVED");
    }

    public List<ProductQualificationRecord> listQualificationsForAdmin(long operatorUserId, long productId) {
        ProductRecord product = getForOrder(productId);
        Long villageId = product.getVillageId();
        boolean allowed = permissionService.canAccess(operatorUserId, "product:manage", null, villageId, null)
                || permissionService.canAccess(operatorUserId, "product:qualification:review", null, villageId, null);
        if (!allowed) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return assetMapper.listQualifications(productId, null);
    }

    @Transactional
    public ProductQualificationRecord reviewQualification(
            long operatorUserId,
            long qualificationId,
            String decision,
            String rejectReason
    ) {
        ProductQualificationRecord qualification = assetMapper.selectQualification(qualificationId);
        if (qualification == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                operatorUserId, "product:qualification:review", null, qualification.getVillageId(), null
        );
        if (!"PENDING".equals(qualification.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "资质当前状态不可审核");
        }
        String status;
        String normalizedReason = rejectReason == null ? null : rejectReason.trim();
        if ("APPROVE".equals(decision)) {
            status = "APPROVED";
            normalizedReason = null;
        } else if ("REJECT".equals(decision)) {
            if (normalizedReason == null || normalizedReason.isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "拒绝资质必须填写原因");
            }
            normalizedReason = normalizedReason.length() > 500
                    ? normalizedReason.substring(0, 500) : normalizedReason;
            status = "REJECTED";
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审核结果不合法");
        }
        if (assetMapper.reviewQualification(qualificationId, status, operatorUserId, normalizedReason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "资质审核状态更新失败");
        }
        return assetMapper.selectQualification(qualificationId);
    }

    private void validateProduct(ProductRecord product) {
        if (product.getVillageId() == null || product.getCategoryId() == null
                || product.getName() == null || product.getName().isBlank()
                || product.getOrigin() == null || product.getOrigin().isBlank()
                || product.getUnit() == null || product.getUnit().isBlank()
                || product.getSalePrice() == null
                || product.getSalePrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品必填信息或价格不合法");
        }
        ProductCategoryRecord category = dictionaryMapper.selectCategory(product.getCategoryId());
        if (category == null || !"ACTIVE".equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品分类不存在或已停用");
        }
        if (product.getTagIds() != null) {
            Set<Long> seen = new HashSet<>();
            for (Long tagId : product.getTagIds()) {
                if (tagId == null || !seen.add(tagId)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "商品标签不合法");
                }
                ProductTagRecord tag = dictionaryMapper.selectTag(tagId);
                if (tag == null || !"ACTIVE".equals(tag.getStatus())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "商品标签不存在或已停用");
                }
            }
        }
    }
}
