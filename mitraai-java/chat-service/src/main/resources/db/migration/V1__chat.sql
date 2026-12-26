CREATE TABLE messages(id bigserial PRIMARY KEY, user_id uuid NOT NULL, character_id text NOT NULL, role text NOT NULL, content text NOT NULL, created_at bigint NOT NULL);
CREATE INDEX messages_conversation ON messages(user_id,character_id,id);
CREATE TABLE memory(user_id uuid, character_id text, summary text NOT NULL, upto bigint NOT NULL, PRIMARY KEY(user_id,character_id));
