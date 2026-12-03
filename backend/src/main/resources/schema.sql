-- =========================================================
-- WayHome schema (MySQL)
-- Run: mysql -u root -p < schema.sql
-- Local/development installation only. JPA_DDL_AUTO=update may update a
-- disposable database; the default setting does not change schema.
-- Local/development installation only. Do not run against the live
-- TiDB Cloud database; review and apply production migrations separately.
-- =========================================================

CREATE DATABASE IF NOT EXISTS wayhome CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE wayhome;

CREATE TABLE IF NOT EXISTS user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    phone       VARCHAR(255),
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(255) NOT NULL,
    status      VARCHAR(255) DEFAULT 'Active',
    token_version BIGINT NOT NULL DEFAULT 0,
    created_at  DATETIME
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS property (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    title         VARCHAR(255) NOT NULL,
    type          VARCHAR(255),
    city          VARCHAR(255),
    state         VARCHAR(255),
    pin           VARCHAR(255),
    location      VARCHAR(255),
    rent_monthly  DOUBLE,
    sale_price    DOUBLE,
    listing_for   VARCHAR(255),
    bedrooms      INT,
    bathrooms     INT,
    area_sqft     DOUBLE,
    furnishing    VARCHAR(255),
    deposit       DOUBLE,
    maintenance   DOUBLE,
    image_url     LONGTEXT,
    latitude      DOUBLE,
    longitude     DOUBLE,
    description   LONGTEXT,
    status        VARCHAR(255) DEFAULT 'PENDING',
    verified      BIT(1) DEFAULT b'0',
    rejection_reason VARCHAR(1000),
    owner_id      BIGINT NOT NULL,
    CONSTRAINT fk_property_owner FOREIGN KEY (owner_id) REFERENCES user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS property_facility (
    property_id BIGINT NOT NULL,
    facility VARCHAR(255) NOT NULL,
    PRIMARY KEY (property_id, facility),
    CONSTRAINT fk_facility_property FOREIGN KEY (property_id) REFERENCES property (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS property_custom_field (
    property_id BIGINT NOT NULL,
    field_name VARCHAR(255) NOT NULL,
    field_value VARCHAR(1000),
    PRIMARY KEY (property_id, field_name),
    CONSTRAINT fk_custom_field_property FOREIGN KEY (property_id) REFERENCES property (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS property_image (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    property_id  BIGINT NOT NULL,
    image_url    LONGTEXT,
    CONSTRAINT fk_image_property FOREIGN KEY (property_id) REFERENCES property (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS university (
    id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    city       VARCHAR(255),
    state      VARCHAR(255),
    latitude   DOUBLE,
    longitude  DOUBLE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_accommodation (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(255),
    type           VARCHAR(255),
    university_id  BIGINT,
    distance_km    DOUBLE,
    rent_monthly   DOUBLE,
    room_type      VARCHAR(255),
    furnishing     VARCHAR(255),
    image_url      LONGTEXT,
    latitude       DOUBLE,
    longitude      DOUBLE,
    description    LONGTEXT,
    rating         DOUBLE,
    review_count   INT,
    available_rooms INT,
    wifi           BIT(1) DEFAULT b'0',
    food           BIT(1) DEFAULT b'0',
    laundry        BIT(1) DEFAULT b'0',
    security       BIT(1) DEFAULT b'0',
    owner_name     VARCHAR(255),
    owner_phone    VARCHAR(255),
    CONSTRAINT fk_accom_university FOREIGN KEY (university_id) REFERENCES university (id)
        ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS application (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    property_id  BIGINT NOT NULL,
    tenant_id    BIGINT NOT NULL,
    status       VARCHAR(255) DEFAULT 'Pending',
    applicant_phone VARCHAR(255),
    message      VARCHAR(2000),
    move_in_date DATE,
    applied_at   DATETIME,
    CONSTRAINT fk_application_property FOREIGN KEY (property_id) REFERENCES property (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_application_tenant FOREIGN KEY (tenant_id) REFERENCES user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS agreement (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id  BIGINT UNIQUE,
    property_id     BIGINT NOT NULL,
    tenant_id       BIGINT NOT NULL,
    owner_id        BIGINT NOT NULL,
    start_date      DATE,
    end_date        DATE,
    monthly_rent    DOUBLE,
    status          VARCHAR(255) DEFAULT 'Active',
    CONSTRAINT fk_agreement_application FOREIGN KEY (application_id) REFERENCES application (id)
        ON DELETE SET NULL,
    CONSTRAINT fk_agreement_property FOREIGN KEY (property_id) REFERENCES property (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_agreement_tenant FOREIGN KEY (tenant_id) REFERENCES user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_agreement_owner FOREIGN KEY (owner_id) REFERENCES user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS message (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id    BIGINT NOT NULL,
    receiver_id  BIGINT NOT NULL,
    property_id  BIGINT,
    content      LONGTEXT,
    sent_at      DATETIME,
    is_read      BIT(1) DEFAULT b'0',
    CONSTRAINT fk_message_sender FOREIGN KEY (sender_id) REFERENCES user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_message_receiver FOREIGN KEY (receiver_id) REFERENCES user (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_message_property FOREIGN KEY (property_id) REFERENCES property (id)
        ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notification (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    title       VARCHAR(255),
    body        VARCHAR(255),
    is_read     BIT(1) DEFAULT b'0',
    created_at  DATETIME,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES user (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS system_setting (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(120) NOT NULL UNIQUE,
    setting_value TEXT,
    description VARCHAR(500),
    updated_at DATETIME
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS audit_log (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_id     BIGINT,
    action       VARCHAR(100) NOT NULL,
    entity_type  VARCHAR(100) NOT NULL,
    entity_id    BIGINT,
    details      TEXT,
    timestamp    DATETIME,
    ip_address   VARCHAR(50)
) ENGINE=InnoDB;

-- =========================================================
-- OTP verification (passwordless Email-OTP login)
-- =========================================================
CREATE TABLE IF NOT EXISTS otp_verification (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    email       VARCHAR(320) NOT NULL,
    otp_hash    VARCHAR(255) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    expires_at  DATETIME(6) NOT NULL,
    attempts    INT          NOT NULL DEFAULT 0,
    used        BIT(1)       NOT NULL DEFAULT b'0',
    purpose     VARCHAR(30)  NOT NULL,
    INDEX idx_otp_email_purpose (email, purpose)
) ENGINE=InnoDB;

-- =========================================================
-- Single-use password reset tokens (token hashes only)
-- =========================================================
CREATE TABLE IF NOT EXISTS password_reset_token (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    email       VARCHAR(320) NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    expires_at  DATETIME(6) NOT NULL,
    used        BIT(1) NOT NULL DEFAULT b'0',
    UNIQUE KEY idx_reset_token_hash (token_hash),
    KEY idx_reset_token_email (email)
) ENGINE=InnoDB;
