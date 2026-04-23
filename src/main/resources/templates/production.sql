-- Thiết lập charset utf8mb4 để hỗ trợ Tiếng Việt và Emoji đầy đủ
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. Bảng Categories (Danh mục)
-- ----------------------------
DROP TABLE IF EXISTS `categories`;
CREATE TABLE `categories` (
                              `category_id` CHAR(36) NOT NULL COMMENT 'UUID',
                              `name` VARCHAR(100) NOT NULL COMMENT 'Tên danh mục',
                              `slug` VARCHAR(150) NOT NULL COMMENT 'URL thân thiện',
                              `parent_id` CHAR(36) DEFAULT NULL COMMENT 'ID danh mục cha',
                              `level` INT DEFAULT 1 COMMENT 'Độ sâu của danh mục',
                              `is_active` BOOLEAN DEFAULT TRUE COMMENT 'Trạng thái hiển thị',
                              `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                              `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                              PRIMARY KEY (`category_id`),
                              UNIQUE KEY `uk_slug` (`slug`),
                              KEY `idx_parent_id` (`parent_id`) -- Index để query cây danh mục nhanh
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Quản lý danh mục sản phẩm';

-- ----------------------------
-- 2. Bảng Brands (Thương hiệu)
-- ----------------------------
DROP TABLE IF EXISTS `brands`;
CREATE TABLE `brands` (
                          `brand_id` CHAR(36) NOT NULL COMMENT 'UUID',
                          `name` VARCHAR(100) NOT NULL,
                          `logo_url` VARCHAR(500) DEFAULT NULL,
                          `description` TEXT,
                          `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                          `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          PRIMARY KEY (`brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Quản lý thương hiệu';

-- ----------------------------
-- 3. Bảng Products (Sản phẩm chung)
-- ----------------------------
DROP TABLE IF EXISTS `products`;
CREATE TABLE `products` (
                            `product_id` CHAR(36) NOT NULL COMMENT 'UUID',
                            `category_id` CHAR(36) NOT NULL,
                            `brand_id` CHAR(36) DEFAULT NULL,
                            `name` VARCHAR(255) NOT NULL COMMENT 'Tên sản phẩm (iPhone 15 Pro Max)',
                            `slug` VARCHAR(300) NOT NULL COMMENT 'URL SEO',
                            `description` LONGTEXT COMMENT 'Nội dung HTML chi tiết',
                            `thumbnail_url` VARCHAR(500) DEFAULT NULL COMMENT 'Ảnh đại diện chính',
                            `is_sold_out` BOOLEAN DEFAULT FALSE COMMENT 'Hết hàng toàn bộ',
                            `is_deleted` BOOLEAN DEFAULT FALSE COMMENT 'Xóa mềm',
                            `is_active` BOOLEAN DEFAULT TRUE COMMENT 'Trạng thái kinh doanh',
                            `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                            `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                            PRIMARY KEY (`product_id`),
                            UNIQUE KEY `uk_slug` (`slug`),
                            KEY `idx_category_active` (`category_id`, `is_active`), -- Index lọc sản phẩm theo danh mục
                            KEY `idx_brand_active` (`brand_id`, `is_active`),       -- Index lọc sản phẩm theo hãng
                            CONSTRAINT `fk_products_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`category_id`),
                            CONSTRAINT `fk_products_brand` FOREIGN KEY (`brand_id`) REFERENCES `brands` (`brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Thông tin chung sản phẩm';

-- ----------------------------
-- 4. Bảng Product SKUs (Phiên bản sản phẩm - QUAN TRỌNG NHẤT)
-- ----------------------------
DROP TABLE IF EXISTS `product_skus`;
CREATE TABLE `product_skus` (
                                `sku_id` CHAR(36) NOT NULL COMMENT 'UUID',
                                `product_id` CHAR(36) NOT NULL,
                                `sku_code` VARCHAR(50) NOT NULL COMMENT 'Mã quản lý kho (IP15PM-TI-256)',
                                `price` DECIMAL(15, 2) NOT NULL COMMENT 'Giá bán hiện tại',
                                `original_price` DECIMAL(15, 2) DEFAULT NULL COMMENT 'Giá niêm yết/Gạch ngang',
                                `stock_quantity` INT DEFAULT 0 COMMENT 'Tồn kho (Backup cho Redis)',
                                `specs` JSON NOT NULL COMMENT 'Lưu: {"color": "Titan", "storage": "256GB"}',
                                `image_url` VARCHAR(500) DEFAULT NULL COMMENT 'Ảnh riêng của phiên bản này',
                                `version` INT DEFAULT 0 COMMENT 'Optimistic Locking (Chống ghi đè)',
                                `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                PRIMARY KEY (`sku_id`),
                                UNIQUE KEY `uk_sku_code` (`sku_code`),
                                KEY `idx_product_id` (`product_id`),
                                CONSTRAINT `fk_skus_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Phiên bản sản phẩm (SKU)';

-- ----------------------------
-- 5. Bảng Product Images (Album ảnh)
-- ----------------------------
DROP TABLE IF EXISTS `product_images`;
CREATE TABLE `product_images` (
                                  `image_id` BIGINT AUTO_INCREMENT NOT NULL,
                                  `product_id` CHAR(36) NOT NULL,
                                  `image_url` VARCHAR(500) NOT NULL,
                                  `is_thumbnail` BOOLEAN DEFAULT FALSE,
                                  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                  PRIMARY KEY (`image_id`),
                                  KEY `idx_product_id` (`product_id`),
                                  CONSTRAINT `fk_images_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Thư viện ảnh sản phẩm';

SET FOREIGN_KEY_CHECKS = 1;

-- --------------------------------------------------------
-- 1. Bảng carts (Giỏ hàng)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS carts (
                                     cart_id CHAR(36) NOT NULL,             -- UUID
    user_id CHAR(36) NOT NULL,             -- ID người dùng
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (cart_id),
    UNIQUE KEY uq_cart_user_id (user_id)   -- Mỗi user chỉ có 1 giỏ hàng
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- 2. Bảng cart_items (Chi tiết giỏ hàng)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS cart_items (
                                          item_id INT AUTO_INCREMENT NOT NULL,   -- ID tự tăng kiểu INT
                                          cart_id CHAR(36) NOT NULL,             -- Thuộc giỏ nào
    sku_id CHAR(36) NOT NULL,              -- Sản phẩm nào
    quantity INT DEFAULT 1,                -- Số lượng
    is_selected BOOLEAN DEFAULT TRUE,      -- Đang được chọn để mua hay không
    added_at DATETIME DEFAULT CURRENT_TIMESTAMP, -- Thời gian thêm

    PRIMARY KEY (item_id),
    KEY idx_cart_items_sku (sku_id),       -- Index để tìm nhanh theo SKU
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (cart_id) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- 3. Bảng orders (Đơn hàng)
-- Lưu ý: Sửa tên từ 'oders' thành 'orders' cho đúng tiếng Anh
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
                                      order_id CHAR(36) NOT NULL,            -- UUID
    order_code VARCHAR(20),                -- Mã đơn (VD: #ORD123)
    user_id CHAR(36) NOT NULL,             -- Người mua
    total_amount DECIMAL(15, 2) NOT NULL,  -- Tổng tiền
    status VARCHAR(20) DEFAULT 'PENDING',  -- Trạng thái
    payment_method VARCHAR(20) NOT NULL,   -- COD, BANKING...
    receiver_info JSON NOT NULL,           -- Thông tin người nhận (JSON)
    note VARCHAR(500),                     -- Ghi chú
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (order_id),
    UNIQUE KEY uq_order_code (order_code), -- Mã đơn không trùng
    KEY idx_orders_user (user_id)          -- Index để user tìm lịch sử nhanh
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- 4. Bảng order_items (Chi tiết đơn hàng - Snapshot)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_items (
                                           item_id INT AUTO_INCREMENT NOT NULL,   -- ID tự tăng kiểu INT
                                           order_id CHAR(36) NOT NULL,            -- Thuộc đơn nào
    sku_id CHAR(36) NOT NULL,              -- ID sản phẩm gốc
    product_name VARCHAR(255) NOT NULL,    -- Lưu tên cứng lúc mua
    sku_info JSON NOT NULL,                -- Lưu cấu hình (Màu, RAM...) JSON
    thumbnail_url VARCHAR(500),            -- Lưu ảnh lúc mua
    price DECIMAL(15, 2) NOT NULL,         -- Giá lúc mua
    quantity INT NOT NULL,                 -- Số lượng
    sub_total DECIMAL(15, 2) NOT NULL,     -- Thành tiền (price * quantity)

    PRIMARY KEY (item_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (order_id) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
-- 1. Bảng vouchers
CREATE TABLE IF NOT EXISTS vouchers (
                                        voucher_id CHAR(36) AUTO_INCREMENT PRIMARY KEY,
                                        code VARCHAR(50) NOT NULL UNIQUE,          -- Mã voucher (VD: SUMMER2024)
    discount_type VARCHAR(20) NOT NULL,        -- PERCENTAGE (Theo %) hoặc FIXED_AMOUNT (Trừ tiền cứng)
    discount_value DECIMAL(15, 2) NOT NULL,    -- Giá trị (VD: 10% hoặc 50.000đ)
    max_discount_amount DECIMAL(15, 2),        -- Giảm tối đa bao nhiêu (cho loại %)
    min_order_value DECIMAL(15, 2) DEFAULT 0,  -- Đơn tối thiểu để áp dụng

    usage_limit INT NOT NULL,                  -- Tổng số lượng voucher phát hành
    usage_count INT DEFAULT 0,                 -- Số lượng đã dùng
    limit_per_user INT DEFAULT 1,              -- Mỗi người được dùng mấy lần

    start_date DATETIME NOT NULL,
    end_date DATETIME NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,

    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    );

-- 2. Bảng voucher_usages (Lịch sử dùng)
CREATE TABLE IF NOT EXISTS voucher_usages (
                                              usage_id CHAR(36) AUTO_INCREMENT PRIMARY KEY,
                                              voucher_id CHAR(36) NOT NULL,
                                              user_id CHAR(36) NOT NULL,
    order_id CHAR(36) NOT NULL,                -- Dùng cho đơn nào
    discount_amount DECIMAL(15, 2) NOT NULL,   -- Số tiền thực tế được giảm
    used_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_usages_voucher FOREIGN KEY (voucher_id) REFERENCES vouchers (voucher_id)
    );
CREATE TABLE IF NOT EXISTS payment_transactions (
                                                    id CHAR(36) NOT NULL,                    -- UUID
    order_id CHAR(36) NOT NULL,              -- Mã đơn hàng
    amount DECIMAL(15, 2) NOT NULL,          -- Số tiền thanh toán
    payment_method VARCHAR(20) NOT NULL,     -- VNPAY, BANKING, COD

    reference_number VARCHAR(100),           -- Mã giao dịch (vnp_TxnRef) để đối soát
    bank_code VARCHAR(20),                   -- Mã ngân hàng (VD: NCB)
    transaction_no VARCHAR(50),              -- Mã giao dịch phía VNPAY trả về (vnp_TransactionNo)
    card_type VARCHAR(20),                   -- Loại thẻ (ATM, VISA...)

    status VARCHAR(20) DEFAULT 'PENDING',    -- PENDING, SUCCESS, FAILED
    message TEXT,                            -- Ghi chú lỗi nếu có

    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    KEY idx_payment_order (order_id)         -- Index để tìm nhanh theo đơn hàng
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
alter table orders
    add original_amount decimal(15, 2) null comment 'gia goc' after total_amount;

alter table orders
    add discount_amount decimal(15, 2) null comment 'tien duoc giam gia' after original_amount;

alter table orders
    add final_amount decimal(15, 2) null comment 'gia cuoi' after discount_amount;

alter table orders
    add voucher_code varchar(50) null comment 'ma da dung' after final_amount;
-- 1. Bảng quản lý các phiên Flash Sale (Ví dụ: Sale 12.12, Sale Tết...)
CREATE TABLE IF NOT EXISTS flash_sales (
                                           id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                           name VARCHAR(255) NOT NULL,          -- Tên chương trình
    start_date DATETIME NOT NULL,        -- Giờ bắt đầu
    end_date DATETIME NOT NULL,          -- Giờ kết thúc
    is_active BOOLEAN DEFAULT TRUE,      -- Trạng thái Bật/Tắt
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng chi tiết sản phẩm trong từng phiên
CREATE TABLE IF NOT EXISTS flash_sale_items (
                                                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                                flash_sale_id BIGINT NOT NULL,       -- Thuộc phiên nào
                                                product_sku_id VARCHAR(50) NOT NULL, -- SKU nào được giảm (Lưu String vì bên Product ID có thể là UUID/String)

    original_price DECIMAL(15, 2) NOT NULL, -- Giá gốc (Lưu lại để đối chiếu)
    sale_price DECIMAL(15, 2) NOT NULL,     -- Giá bán trong Flash Sale

    total_quantity INT NOT NULL,         -- Tổng số lượng tung ra bán (VD: 100 cái)
    sold_quantity INT DEFAULT 0,         -- Số lượng đã bán được (VD: 5 cái)

    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- Tạo khóa ngoại liên kết với bảng flash_sales
    CONSTRAINT fk_flash_sale_items_flash_sale
    FOREIGN KEY (flash_sale_id) REFERENCES flash_sales(id) ON DELETE CASCADE,

    -- Tạo Index để tìm kiếm nhanh theo SKU (quan trọng khi check giá)
    INDEX idx_flash_sale_sku (product_sku_id),
    INDEX idx_flash_sale_id (flash_sale_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
alter table order_items
    add flash_sale_item_id varchar(36) null after sku_id;