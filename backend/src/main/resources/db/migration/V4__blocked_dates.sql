CREATE TABLE provider_blocked_dates (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  provider_id BIGINT NOT NULL,
  blocked_on DATE NOT NULL,
  UNIQUE (provider_id, blocked_on),
  FOREIGN KEY (provider_id) REFERENCES provider_profiles(id)
);
