ALTER TABLE services ADD duration_minutes INT NOT NULL DEFAULT 60;
ALTER TABLE bookings ADD duration_minutes INT NOT NULL DEFAULT 60;
CREATE TABLE booking_status_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  changed_by BIGINT NOT NULL,
  changed_at DATETIME NOT NULL,
  FOREIGN KEY (booking_id) REFERENCES bookings(id),
  FOREIGN KEY (changed_by) REFERENCES users(id)
);
