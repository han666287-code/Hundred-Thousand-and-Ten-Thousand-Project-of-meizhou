package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.automobile.domain.AutomobileBrandRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelColorRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelImageRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelVersionRecord;
import com.yunshangdongshi.automobile.domain.AutomobilePriceRecord;
import com.yunshangdongshi.automobile.persistence.AutomobileAssetMapper;
import com.yunshangdongshi.automobile.persistence.AutomobileBrandMapper;
import com.yunshangdongshi.automobile.persistence.AutomobileModelMapper;
import com.yunshangdongshi.automobile.persistence.AutomobileReportMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.application.FileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AutomobileCatalogService {
    public static final String READ_PERMISSION = "automobile:read";
    public static final String MANAGE_PERMISSION = "automobile:manage";
    private static final String GAC_BRAND_GROUP = "GAC";
    private static final Set<String> BRAND_STATUSES = Set.of("ACTIVE", "DISABLED");
    private static final Set<String> MODEL_STATUSES = Set.of(
            "DRAFT", "ON_SHELF", "OFF_SHELF"
    );
    private static final Set<String> PRICE_TYPES = Set.of(
            "GUIDE_PRICE", "DEALER_QUOTE"
    );
    private static final List<String> PRICE_TYPE_ORDER = List.of(
            "GUIDE_PRICE", "DEALER_QUOTE"
    );

    private final AutomobileBrandMapper brandMapper;
    private final AutomobileModelMapper modelMapper;
    private final AutomobileAssetMapper assetMapper;
    private final AutomobileReportMapper reportMapper;
    private final PermissionService permissionService;
    private final FileService fileService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AutomobileCatalogService(
            AutomobileBrandMapper brandMapper,
            AutomobileModelMapper modelMapper,
            AutomobileAssetMapper assetMapper,
            AutomobileReportMapper reportMapper,
            PermissionService permissionService,
            FileService fileService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.brandMapper = brandMapper;
        this.modelMapper = modelMapper;
        this.assetMapper = assetMapper;
        this.reportMapper = reportMapper;
        this.permissionService = permissionService;
        this.fileService = fileService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public List<BrandView> listPublicBrands() {
        return brandMapper.selectActive().stream()
                .map(this::toBrandView)
                .toList();
    }

    public List<BrandView> listAdminBrands(long operatorUserId) {
        requireRead(operatorUserId);
        return brandMapper.selectAllAdmin().stream()
                .map(this::toBrandView)
                .toList();
    }

    @Transactional
    public BrandView createBrand(long operatorUserId, BrandCommand command) {
        requireManage(operatorUserId);
        String brandName = requiredText(command.brandName(), "品牌名称", 100);
        if (brandMapper.selectByName(brandName) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "广汽品牌已存在");
        }
        AutomobileBrandRecord brand = new AutomobileBrandRecord();
        brand.setBrandNo("AUB-" + UUID.randomUUID());
        brand.setBrandName(brandName);
        brand.setBrandGroup(GAC_BRAND_GROUP);
        brand.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        brand.setStatus(normalizeBrandStatus(command.status(), "ACTIVE"));
        brand.setCreatedBy(operatorUserId);
        brandMapper.insert(brand);
        audit(operatorUserId, "CREATE_BRAND", "AUTOMOBILE_BRAND", brand.getBrandNo(), brandName);
        return toBrandView(brandMapper.selectByNo(brand.getBrandNo()));
    }

    @Transactional
    public BrandView updateBrand(
            long operatorUserId,
            String brandNo,
            BrandCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileBrandRecord existing = requireBrand(brandNo);
        String brandName = requiredText(command.brandName(), "品牌名称", 100);
        AutomobileBrandRecord sameName = brandMapper.selectByName(brandName);
        if (sameName != null && !sameName.getId().equals(existing.getId())) {
            throw new BusinessException(ErrorCode.CONFLICT, "广汽品牌已存在");
        }
        int sortOrder = command.sortOrder() == null
                ? existing.getSortOrder() : command.sortOrder();
        String status = normalizeBrandStatus(command.status(), existing.getStatus());
        brandMapper.update(existing.getBrandNo(), brandName, sortOrder, status);
        audit(
                operatorUserId, "UPDATE_BRAND", "AUTOMOBILE_BRAND",
                existing.getBrandNo(), brandName + "/" + status
        );
        return toBrandView(brandMapper.selectByNo(existing.getBrandNo()));
    }

    public List<String> listPublicCategories() {
        return modelMapper.selectPublicCategories();
    }

    public PageResult<ModelSummaryView> listPublicModels(
            String keyword,
            Long brandId,
            String categoryCode,
            int page,
            int pageSize
    ) {
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedCategory = optionalText(categoryCode, 32);
        Long normalizedBrandId = positiveIdOrNull(brandId, "品牌编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = modelMapper.countPublic(
                normalizedKeyword, normalizedBrandId, normalizedCategory
        );
        List<ModelSummaryView> items = modelMapper.selectPublic(
                normalizedKeyword,
                normalizedBrandId,
                normalizedCategory,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(model -> toSummary(model, true)).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public ModelDetailView getPublicModel(String modelNo) {
        AutomobileModelRecord model = modelMapper.selectByNo(requiredText(modelNo, "车型编号", 64));
        if (model == null
                || !"ON_SHELF".equals(model.getStatus())
                || !"ACTIVE".equals(model.getBrandStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        reportMapper.insertModelView(
                model.getId(),
                model.getModelNo(),
                LocalDateTime.now(ZoneOffset.UTC)
        );
        return toDetail(model, true);
    }

    public PageResult<ModelSummaryView> listAdminModels(
            long operatorUserId,
            String keyword,
            Long brandId,
            String categoryCode,
            String status,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedCategory = optionalText(categoryCode, 32);
        String normalizedStatus = normalizeModelStatusFilter(status);
        Long normalizedBrandId = positiveIdOrNull(brandId, "品牌编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = modelMapper.countAdmin(
                normalizedKeyword, normalizedBrandId, normalizedCategory, normalizedStatus
        );
        List<ModelSummaryView> items = modelMapper.selectAdmin(
                normalizedKeyword,
                normalizedBrandId,
                normalizedCategory,
                normalizedStatus,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(model -> toSummary(model, false)).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public ModelDetailView getAdminModel(long operatorUserId, String modelNo) {
        requireRead(operatorUserId);
        return toDetail(requireModel(modelNo), false);
    }

    @Transactional
    public ModelDetailView createModel(long operatorUserId, ModelCommand command) {
        requireManage(operatorUserId);
        AutomobileBrandRecord brand = requireActiveBrand(command.brandId());
        String categoryCode = requiredText(command.categoryCode(), "车型分类", 32);
        String modelName = requiredText(command.modelName(), "车型名称", 200);
        String summary = optionalText(command.summary(), 500);
        String description = optionalText(command.description(), 20000);
        String parametersJson = validateParametersJson(command.parametersJson());
        if (modelMapper.selectByBrandAndName(brand.getId(), modelName) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "同一品牌下车型名称已存在");
        }
        AutomobileModelRecord model = new AutomobileModelRecord();
        model.setModelNo("AUM-" + UUID.randomUUID());
        model.setBrandId(brand.getId());
        model.setCategoryCode(categoryCode);
        model.setModelName(modelName);
        model.setSummary(summary);
        model.setDescription(description);
        model.setParametersJson(parametersJson);
        model.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        model.setCreatedBy(operatorUserId);
        modelMapper.insert(model);
        audit(
                operatorUserId, "CREATE_MODEL", "AUTOMOBILE_MODEL",
                model.getModelNo(), brand.getBrandName() + "/" + modelName
        );
        return toDetail(modelMapper.selectByNo(model.getModelNo()), false);
    }

    @Transactional
    public ModelDetailView updateModel(
            long operatorUserId,
            String modelNo,
            ModelCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord existing = requireModel(modelNo);
        AutomobileBrandRecord brand = requireActiveBrand(command.brandId());
        String categoryCode = requiredText(command.categoryCode(), "车型分类", 32);
        String modelName = requiredText(command.modelName(), "车型名称", 200);
        String summary = optionalText(command.summary(), 500);
        String description = optionalText(command.description(), 20000);
        String parametersJson = validateParametersJson(command.parametersJson());
        AutomobileModelRecord sameName = modelMapper.selectByBrandAndName(
                brand.getId(), modelName
        );
        if (sameName != null && !sameName.getId().equals(existing.getId())) {
            throw new BusinessException(ErrorCode.CONFLICT, "同一品牌下车型名称已存在");
        }
        int sortOrder = command.sortOrder() == null
                ? existing.getSortOrder() : command.sortOrder();
        modelMapper.update(
                existing.getId(),
                brand.getId(),
                categoryCode,
                modelName,
                summary,
                description,
                parametersJson,
                sortOrder
        );
        audit(
                operatorUserId, "UPDATE_MODEL", "AUTOMOBILE_MODEL",
                existing.getModelNo(), brand.getBrandName() + "/" + modelName
        );
        return toDetail(modelMapper.selectByNo(existing.getModelNo()), false);
    }

    @Transactional
    public List<ModelImageView> replaceMedia(
            long operatorUserId,
            String modelNo,
            List<String> fileNos
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        List<String> files = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (fileNos != null) {
            for (String fileNo : fileNos) {
                if (fileNo == null || fileNo.isBlank()) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "车型图片文件编号不合法");
                }
                String normalized = fileNo.trim();
                if (!seen.add(normalized)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "车型图片不能重复");
                }
                files.add(normalized);
            }
        }
        for (String fileNo : files) {
            fileService.requireOwnedImage(operatorUserId, fileNo);
        }
        assetMapper.deleteImages(model.getId());
        for (int index = 0; index < files.size(); index++) {
            AutomobileModelImageRecord image = new AutomobileModelImageRecord();
            image.setModelId(model.getId());
            image.setFileNo(files.get(index));
            image.setSortOrder(index);
            image.setCreatedBy(operatorUserId);
            assetMapper.insertImage(image);
        }
        audit(
                operatorUserId, "REPLACE_MODEL_MEDIA", "AUTOMOBILE_MODEL",
                model.getModelNo(), "images=" + files.size()
        );
        return images(model.getId());
    }

    @Transactional
    public ColorView addColor(
            long operatorUserId,
            String modelNo,
            ColorCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        String colorName = requiredText(command.colorName(), "颜色名称", 100);
        String colorHex = normalizeHex(command.colorHex());
        ensureColorNameAvailable(model.getId(), colorName, null);
        AutomobileModelColorRecord color = new AutomobileModelColorRecord();
        color.setModelId(model.getId());
        color.setColorName(colorName);
        color.setColorHex(colorHex);
        color.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        color.setStatus(normalizeActiveStatus(command.status(), "ACTIVE"));
        color.setCreatedBy(operatorUserId);
        assetMapper.insertColor(color);
        audit(
                operatorUserId, "ADD_MODEL_COLOR", "AUTOMOBILE_MODEL",
                model.getModelNo(), colorName
        );
        return toColorView(assetMapper.selectColor(color.getId(), model.getId()));
    }

    @Transactional
    public ColorView updateColor(
            long operatorUserId,
            String modelNo,
            long colorId,
            ColorCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        AutomobileModelColorRecord existing = assetMapper.selectColor(colorId, model.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String colorName = requiredText(command.colorName(), "颜色名称", 100);
        ensureColorNameAvailable(model.getId(), colorName, colorId);
        String colorHex = command.colorHex() == null
                ? existing.getColorHex() : normalizeHex(command.colorHex());
        int sortOrder = command.sortOrder() == null
                ? existing.getSortOrder() : command.sortOrder();
        String status = normalizeActiveStatus(command.status(), existing.getStatus());
        assetMapper.updateColor(
                colorId, model.getId(), colorName, colorHex, sortOrder, status
        );
        audit(
                operatorUserId, "UPDATE_MODEL_COLOR", "AUTOMOBILE_MODEL",
                model.getModelNo(), colorName + "/" + status
        );
        return toColorView(assetMapper.selectColor(colorId, model.getId()));
    }

    @Transactional
    public VersionView addVersion(
            long operatorUserId,
            String modelNo,
            VersionCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        String versionName = requiredText(command.versionName(), "版本名称", 150);
        Integer versionYear = normalizeVersionYear(command.versionYear());
        ensureVersionNameAvailable(model.getId(), versionName, null);
        AutomobileModelVersionRecord version = new AutomobileModelVersionRecord();
        version.setModelId(model.getId());
        version.setVersionName(versionName);
        version.setVersionYear(versionYear);
        version.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        version.setStatus(normalizeActiveStatus(command.status(), "ACTIVE"));
        version.setCreatedBy(operatorUserId);
        assetMapper.insertVersion(version);
        audit(
                operatorUserId, "ADD_MODEL_VERSION", "AUTOMOBILE_MODEL",
                model.getModelNo(), versionName
        );
        return toVersionView(assetMapper.selectVersion(version.getId(), model.getId()));
    }

    @Transactional
    public VersionView updateVersion(
            long operatorUserId,
            String modelNo,
            long versionId,
            VersionCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        AutomobileModelVersionRecord existing =
                assetMapper.selectVersion(versionId, model.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String versionName = requiredText(command.versionName(), "版本名称", 150);
        ensureVersionNameAvailable(model.getId(), versionName, versionId);
        Integer versionYear = command.versionYear() == null
                ? existing.getVersionYear() : normalizeVersionYear(command.versionYear());
        int sortOrder = command.sortOrder() == null
                ? existing.getSortOrder() : command.sortOrder();
        String status = normalizeActiveStatus(command.status(), existing.getStatus());
        assetMapper.updateVersion(
                versionId, model.getId(), versionName, versionYear, sortOrder, status
        );
        audit(
                operatorUserId, "UPDATE_MODEL_VERSION", "AUTOMOBILE_MODEL",
                model.getModelNo(), versionName + "/" + status
        );
        return toVersionView(assetMapper.selectVersion(versionId, model.getId()));
    }

    @Transactional
    public PriceView recordPrice(
            long operatorUserId,
            String modelNo,
            PriceCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        String priceType = command.priceType() == null
                ? null : command.priceType().trim();
        if (priceType == null || !PRICE_TYPES.contains(priceType)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "价格类型必须为 GUIDE_PRICE 或 DEALER_QUOTE"
            );
        }
        BigDecimal amount = command.amount();
        if (amount == null
                || amount.signum() <= 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "价格必须大于 0 且最多保留两位小数"
            );
        }
        String sourceName = requiredText(command.sourceName(), "价格来源", 200);
        String sourceReference = optionalText(command.sourceReference(), 500);
        if (command.quotedAt() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "价格时间不能为空");
        }
        AutomobilePriceRecord price = new AutomobilePriceRecord();
        price.setModelId(model.getId());
        price.setPriceType(priceType);
        price.setAmount(amount);
        price.setSourceName(sourceName);
        price.setSourceReference(sourceReference);
        price.setQuotedAt(LocalDateTime.ofInstant(command.quotedAt(), ZoneOffset.UTC));
        price.setRecordedBy(operatorUserId);
        assetMapper.insertPrice(price);
        audit(
                operatorUserId, "RECORD_PRICE_SOURCE", "AUTOMOBILE_MODEL",
                model.getModelNo(), priceType + ":" + sourceName
        );
        return assetMapper.listPrices(model.getId()).stream()
                .filter(item -> item.getId().equals(price.getId()))
                .findFirst()
                .map(this::toPriceView)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONFLICT, "价格记录回读失败"));
    }

    public List<PriceView> listPrices(long operatorUserId, String modelNo) {
        requireRead(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        return assetMapper.listPrices(model.getId()).stream()
                .map(this::toPriceView)
                .toList();
    }

    @Transactional
    public ModelDetailView publishModel(long operatorUserId, String modelNo) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        if ("ON_SHELF".equals(model.getStatus())) {
            return toDetail(model, false);
        }
        if (!"ACTIVE".equals(model.getBrandStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "品牌已停用，不能上架车型");
        }
        modelMapper.markOnShelf(
                model.getId(), LocalDateTime.now(ZoneOffset.UTC)
        );
        audit(
                operatorUserId, "PUBLISH_MODEL", "AUTOMOBILE_MODEL",
                model.getModelNo(), model.getModelName()
        );
        return toDetail(modelMapper.selectByNo(model.getModelNo()), false);
    }

    @Transactional
    public ModelDetailView offShelfModel(long operatorUserId, String modelNo) {
        requireManage(operatorUserId);
        AutomobileModelRecord model = requireModel(modelNo);
        if ("OFF_SHELF".equals(model.getStatus())) {
            return toDetail(model, false);
        }
        if (!"ON_SHELF".equals(model.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "草稿车型无需下架");
        }
        modelMapper.markOffShelf(model.getId(), LocalDateTime.now(ZoneOffset.UTC));
        audit(
                operatorUserId, "OFF_SHELF_MODEL", "AUTOMOBILE_MODEL",
                model.getModelNo(), "下架保留图片、颜色、版本和价格关联"
        );
        return toDetail(modelMapper.selectByNo(model.getModelNo()), false);
    }

    private ModelSummaryView toSummary(AutomobileModelRecord model, boolean publicOnly) {
        return new ModelSummaryView(
                model.getModelNo(),
                model.getId(),
                model.getBrandId(),
                model.getBrandNo(),
                model.getBrandName(),
                model.getCategoryCode(),
                model.getModelName(),
                model.getSummary(),
                model.getStatus(),
                model.getSortOrder(),
                images(model.getId()),
                colors(model.getId(), publicOnly),
                versions(model.getId(), publicOnly),
                latestPrices(assetMapper.listPrices(model.getId()).stream()
                        .map(this::toPriceView)
                        .toList())
        );
    }

    private ModelDetailView toDetail(AutomobileModelRecord model, boolean publicOnly) {
        List<PriceView> allPrices = assetMapper.listPrices(model.getId()).stream()
                .map(this::toPriceView)
                .toList();
        return new ModelDetailView(
                model.getModelNo(),
                model.getId(),
                model.getBrandId(),
                model.getBrandNo(),
                model.getBrandName(),
                model.getCategoryCode(),
                model.getModelName(),
                model.getSummary(),
                model.getDescription(),
                model.getParametersJson(),
                model.getStatus(),
                model.getSortOrder(),
                images(model.getId()),
                colors(model.getId(), publicOnly),
                versions(model.getId(), publicOnly),
                latestPrices(allPrices),
                publicOnly ? List.of() : allPrices,
                model.getPublishedAt(),
                model.getOffShelfAt(),
                model.getCreatedAt(),
                model.getUpdatedAt()
        );
    }

    private List<ModelImageView> images(long modelId) {
        return assetMapper.listImages(modelId).stream()
                .map(image -> new ModelImageView(
                        image.getFileNo(),
                        safeImageUrl(image.getFileNo()),
                        image.getSortOrder()
                ))
                .toList();
    }

    private List<ColorView> colors(long modelId, boolean activeOnly) {
        return assetMapper.listColors(modelId).stream()
                .filter(color -> !activeOnly || "ACTIVE".equals(color.getStatus()))
                .map(this::toColorView)
                .toList();
    }

    private List<VersionView> versions(long modelId, boolean activeOnly) {
        return assetMapper.listVersions(modelId).stream()
                .filter(version -> !activeOnly || "ACTIVE".equals(version.getStatus()))
                .map(this::toVersionView)
                .toList();
    }

    private List<PriceView> latestPrices(List<PriceView> prices) {
        Map<String, PriceView> latest = new HashMap<>();
        for (PriceView price : prices) {
            latest.putIfAbsent(price.priceType(), price);
        }
        List<PriceView> ordered = new ArrayList<>();
        for (String type : PRICE_TYPE_ORDER) {
            PriceView price = latest.remove(type);
            if (price != null) {
                ordered.add(price);
            }
        }
        ordered.addAll(latest.values());
        return ordered;
    }

    private String safeImageUrl(String fileNo) {
        try {
            URI url = fileService.getPublicImageUrl(fileNo);
            return url == null ? null : url.toString();
        } catch (BusinessException exception) {
            return null;
        }
    }

    private BrandView toBrandView(AutomobileBrandRecord brand) {
        return new BrandView(
                brand.getId(),
                brand.getBrandNo(),
                brand.getBrandName(),
                brand.getBrandGroup(),
                brand.getSortOrder(),
                brand.getStatus()
        );
    }

    private ColorView toColorView(AutomobileModelColorRecord color) {
        return new ColorView(
                color.getId(),
                color.getColorName(),
                color.getColorHex(),
                color.getSortOrder(),
                color.getStatus()
        );
    }

    private VersionView toVersionView(AutomobileModelVersionRecord version) {
        return new VersionView(
                version.getId(),
                version.getVersionName(),
                version.getVersionYear(),
                version.getSortOrder(),
                version.getStatus()
        );
    }

    private PriceView toPriceView(AutomobilePriceRecord price) {
        return new PriceView(
                price.getId(),
                price.getPriceType(),
                price.getAmount(),
                price.getSourceName(),
                price.getSourceReference(),
                price.getQuotedAt()
        );
    }

    private void requireRead(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, READ_PERMISSION, null, null, null
        );
    }

    private void requireManage(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, MANAGE_PERMISSION, null, null, null
        );
    }

    private AutomobileBrandRecord requireBrand(String brandNo) {
        AutomobileBrandRecord brand = brandMapper.selectByNo(
                requiredText(brandNo, "品牌编号", 64)
        );
        if (brand == null || !GAC_BRAND_GROUP.equals(brand.getBrandGroup())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return brand;
    }

    private AutomobileBrandRecord requireActiveBrand(Long brandId) {
        if (brandId == null || brandId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "品牌编号不合法");
        }
        AutomobileBrandRecord brand = brandMapper.selectById(brandId);
        if (brand == null || !GAC_BRAND_GROUP.equals(brand.getBrandGroup())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ACTIVE".equals(brand.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "品牌已停用");
        }
        return brand;
    }

    private AutomobileModelRecord requireModel(String modelNo) {
        AutomobileModelRecord model = modelMapper.selectByNo(
                requiredText(modelNo, "车型编号", 64)
        );
        if (model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return model;
    }

    private String normalizeBrandStatus(String status, String defaultStatus) {
        if (status == null || status.isBlank()) {
            return defaultStatus;
        }
        String normalized = status.trim();
        if (!BRAND_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "品牌状态不合法");
        }
        return normalized;
    }

    private String normalizeActiveStatus(String status, String defaultStatus) {
        if (status == null || status.isBlank()) {
            return defaultStatus;
        }
        String normalized = status.trim();
        if (!Set.of("ACTIVE", "DISABLED").contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态不合法");
        }
        return normalized;
    }

    private String normalizeModelStatusFilter(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim();
        if (!MODEL_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "车型状态不合法");
        }
        return normalized;
    }

    private Long positiveIdOrNull(Long id, String message) {
        if (id == null) {
            return null;
        }
        if (id <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return id;
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
    }

    private String optionalText(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文本长度超过限制");
        }
        return normalized;
    }

    private String validateParametersJson(String value) {
        String normalized = optionalText(value, 20000);
        if (normalized == null) {
            return null;
        }
        try {
            Object parsed = objectMapper.readValue(normalized, Object.class);
            if (!(parsed instanceof Map<?, ?>) && !(parsed instanceof List<?>)) {
                throw new IllegalArgumentException("not container");
            }
            return normalized;
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "车型参数必须为 JSON 对象或数组"
            );
        }
    }

    private String normalizeHex(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (!normalized.matches("^#[0-9a-fA-F]{3}([0-9a-fA-F]{3})?$")) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "颜色十六进制必须为 #RGB 或 #RRGGBB"
            );
        }
        return normalized;
    }

    private Integer normalizeVersionYear(Integer year) {
        if (year == null) {
            return null;
        }
        if (year <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "版本年份必须为正整数");
        }
        return year;
    }

    private void ensureColorNameAvailable(long modelId, String colorName, Long currentId) {
        AutomobileModelColorRecord existing =
                assetMapper.selectColorByName(modelId, colorName);
        if (existing != null
                && (currentId == null || !existing.getId().equals(currentId))) {
            throw new BusinessException(ErrorCode.CONFLICT, "该颜色已存在");
        }
    }

    private void ensureVersionNameAvailable(long modelId, String versionName, Long currentId) {
        AutomobileModelVersionRecord existing =
                assetMapper.selectVersionByName(modelId, versionName);
        if (existing != null
                && (currentId == null || !existing.getId().equals(currentId))) {
            throw new BusinessException(ErrorCode.CONFLICT, "该版本已存在");
        }
    }

    private void audit(
            long operatorUserId,
            String actionCode,
            String objectType,
            String objectId,
            String reason
    ) {
        auditService.record(
                operatorUserId, null, null, "AUTOMOBILE",
                actionCode, objectType, objectId, "SUCCESS", reason
        );
    }

    public record BrandCommand(String brandName, Integer sortOrder, String status) {
    }

    public record ModelCommand(
            Long brandId,
            String categoryCode,
            String modelName,
            String summary,
            String description,
            String parametersJson,
            Integer sortOrder
    ) {
    }

    public record ColorCommand(
            String colorName,
            String colorHex,
            Integer sortOrder,
            String status
    ) {
    }

    public record VersionCommand(
            String versionName,
            Integer versionYear,
            Integer sortOrder,
            String status
    ) {
    }

    public record PriceCommand(
            String priceType,
            BigDecimal amount,
            String sourceName,
            String sourceReference,
            Instant quotedAt
    ) {
    }

    public record BrandView(
            Long id,
            String brandNo,
            String brandName,
            String brandGroup,
            int sortOrder,
            String status
    ) {
    }

    public record ModelImageView(String fileNo, String url, int sortOrder) {
    }

    public record ColorView(
            Long id,
            String colorName,
            String colorHex,
            int sortOrder,
            String status
    ) {
    }

    public record VersionView(
            Long id,
            String versionName,
            Integer versionYear,
            int sortOrder,
            String status
    ) {
    }

    public record PriceView(
            Long id,
            String priceType,
            BigDecimal amount,
            String sourceName,
            String sourceReference,
            LocalDateTime quotedAt
    ) {
    }

    public record ModelSummaryView(
            String modelNo,
            Long modelId,
            Long brandId,
            String brandNo,
            String brandName,
            String categoryCode,
            String modelName,
            String summary,
            String status,
            int sortOrder,
            List<ModelImageView> images,
            List<ColorView> colors,
            List<VersionView> versions,
            List<PriceView> latestPrices
    ) {
    }

    public record ModelDetailView(
            String modelNo,
            Long modelId,
            Long brandId,
            String brandNo,
            String brandName,
            String categoryCode,
            String modelName,
            String summary,
            String description,
            String parametersJson,
            String status,
            int sortOrder,
            List<ModelImageView> images,
            List<ColorView> colors,
            List<VersionView> versions,
            List<PriceView> latestPrices,
            List<PriceView> priceHistory,
            LocalDateTime publishedAt,
            LocalDateTime offShelfAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record PageResult<T>(
            long total,
            int page,
            int pageSize,
            List<T> items
    ) {
    }
}
