CREATE TABLE cases (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  applicant VARCHAR(120) NOT NULL,
  amount DECIMAL(14,2) NOT NULL,
  status VARCHAR(30) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  risk_score INT NULL,
  instance_key BIGINT NULL
);

CREATE TABLE case_events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  case_id BIGINT NOT NULL,
  step VARCHAR(40) NOT NULL,
  at DATETIME(6) NOT NULL,
  CONSTRAINT fk_case_events_case FOREIGN KEY (case_id) REFERENCES cases (id)
);

CREATE INDEX idx_case_events_case ON case_events (case_id);
