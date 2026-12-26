ALTER TABLE bookings ADD cancel_reason VARCHAR(250);
CREATE TABLE favourites (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  provider_id BIGINT NOT NULL,
  UNIQUE (customer_id, provider_id),
  FOREIGN KEY (customer_id) REFERENCES users(id),
  FOREIGN KEY (provider_id) REFERENCES provider_profiles(id)
);
