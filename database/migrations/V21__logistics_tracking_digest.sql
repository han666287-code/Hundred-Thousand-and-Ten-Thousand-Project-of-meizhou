ALTER TABLE logistics_tracking ADD COLUMN result_digest CHAR(64) NULL;
CREATE UNIQUE INDEX uk_tracking_package_digest
    ON logistics_tracking(package_no, result_digest);
