package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import com.yunshangdongshi.product.persistence.ProductDictionaryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ProductDictionaryService {
    private static final Set<String> STATUSES = Set.of("ACTIVE", "DISABLED");
    private final ProductDictionaryMapper mapper;
    private final PermissionService permissionService;

    public ProductDictionaryService(ProductDictionaryMapper mapper, PermissionService permissionService) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public List<ProductCategoryRecord> listCategories() {
        return mapper.listCategories();
    }

    public List<ProductTagRecord> listTags() {
        return mapper.listTags();
    }

    @Transactional
    public ProductCategoryRecord createCategory(
            long operatorUserId,
            String categoryCode,
            String categoryName,
            Integer sortOrder,
            Long parentId
    ) {
        requireDictionaryManage(operatorUserId);
        String code = requireText(categoryCode, "分类编码不合法", 64);
        String name = requireText(categoryName, "分类名称不合法", 100);
        if (mapper.selectCategoryByCode(code) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "分类编码已存在");
        }
        validateParent(parentId, null);
        ProductCategoryRecord record = new ProductCategoryRecord();
        record.setParentId(parentId);
        record.setCategoryCode(code);
        record.setCategoryName(name);
        record.setSortOrder(sortOrder == null ? 0 : sortOrder);
        record.setStatus("ACTIVE");
        mapper.insertCategory(record);
        return mapper.selectCategory(record.getId());
    }

    @Transactional
    public ProductCategoryRecord updateCategory(
            long operatorUserId,
            long categoryId,
            String categoryName,
            Integer sortOrder,
            String status,
            Long parentId
    ) {
        requireDictionaryManage(operatorUserId);
        ProductCategoryRecord existing = mapper.selectCategory(categoryId);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String name = requireText(categoryName, "分类名称不合法", 100);
        String normalizedStatus = validateStatus(status);
        validateParent(parentId, categoryId);
        mapper.updateCategory(
                categoryId, parentId, name,
                sortOrder == null ? existing.getSortOrder() : sortOrder, normalizedStatus
        );
        return mapper.selectCategory(categoryId);
    }

    @Transactional
    public ProductTagRecord createTag(
            long operatorUserId,
            String tagCode,
            String tagName,
            Integer sortOrder
    ) {
        requireDictionaryManage(operatorUserId);
        String code = requireText(tagCode, "标签编码不合法", 64);
        String name = requireText(tagName, "标签名称不合法", 100);
        if (mapper.selectTagByCode(code) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "标签编码已存在");
        }
        ProductTagRecord record = new ProductTagRecord();
        record.setTagCode(code);
        record.setTagName(name);
        record.setSortOrder(sortOrder == null ? 0 : sortOrder);
        record.setStatus("ACTIVE");
        record.setCreatedBy(operatorUserId);
        mapper.insertTag(record);
        return mapper.selectTag(record.getId());
    }

    @Transactional
    public ProductTagRecord updateTag(
            long operatorUserId,
            long tagId,
            String tagName,
            Integer sortOrder,
            String status
    ) {
        requireDictionaryManage(operatorUserId);
        ProductTagRecord existing = mapper.selectTag(tagId);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String name = requireText(tagName, "标签名称不合法", 100);
        String normalizedStatus = validateStatus(status);
        mapper.updateTag(
                tagId, name,
                sortOrder == null ? existing.getSortOrder() : sortOrder, normalizedStatus
        );
        return mapper.selectTag(tagId);
    }

    private void validateParent(Long parentId, Long selfId) {
        if (parentId == null) {
            return;
        }
        if (selfId != null && parentId.equals(selfId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分类父级不能是自身");
        }
        if (mapper.selectCategory(parentId) == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "父分类不存在");
        }
    }

    private void requireDictionaryManage(long operatorUserId) {
        permissionService.requireAccess(operatorUserId, "product:dictionary:manage", null, null, null);
    }

    private String validateStatus(String status) {
        String normalized = status == null || status.isBlank() ? "ACTIVE" : status.trim();
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态不合法");
        }
        return normalized;
    }

    private String requireText(String value, String message, int maxLength) {
        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value.trim();
    }
}

