CREATE TABLE users(id uuid PRIMARY KEY, username varchar(30) UNIQUE NOT NULL, password_hash text NOT NULL, trial_ends bigint NOT NULL);
