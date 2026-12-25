CREATE TABLE product_category (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    parent_id BIGINT UNSIGNED NULL,
    category_code VARCHAR(64) NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_category_code (category_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE product (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    product_no VARCHAR(64) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    category_id BIGINT UNSIGNED NOT NULL,
    name VARCHAR(200) NOT NULL,
    subtitle VARCHAR(255) NULL,
    description MEDIUMTEXT NULL,
    origin VARCHAR(255) NOT NULL,
    package_description VARCHAR(500) NULL,
    sale_price DECIMAL(12,2) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    stock_quantity INT UNSIGNED NOT NULL DEFAULT 0,
    purchase_limit INT UNSIGNED NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_no (product_no),
    KEY idx_product_sale (village_id, status, category_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE product_favorite (
    user_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, product_id),
    KEY idx_favorite_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE product_review (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_item_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    rating TINYINT UNSIGNED NOT NULL,
    content VARCHAR(2000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_order_item (order_item_id),
    KEY idx_review_product (product_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO product_category(category_code, category_name, sort_order)
VALUES ('AGRI', '农产品', 1);

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('product:read', '查看商品', 'PRODUCT', 'READ'),
    ('product:manage', '管理商品', 'PRODUCT', 'MANAGE'),
    ('inventory:read', '查看库存', 'INVENTORY', 'READ'),
    ('inventory:manage', '管理库存', 'INVENTORY', 'MANAGE'),
    ('order:read', '查看订单', 'ORDER', 'READ'),
    ('order:manage', '管理订单', 'ORDER', 'MANAGE'),
    ('payment:manage', '管理支付', 'PAYMENT', 'MANAGE'),
    ('aftersale:manage', '管理售后', 'AFTERSALE', 'MANAGE'),
    ('logistics:manage', '管理物流', 'LOGISTICS', 'MANAGE');
