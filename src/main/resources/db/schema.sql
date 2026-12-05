CREATE TABLE member_account (
 member_id VARCHAR2(30 CHAR) PRIMARY KEY, password_hash VARCHAR2(100 CHAR) NOT NULL,
 name VARCHAR2(60 CHAR) NOT NULL, phone VARCHAR2(30 CHAR), email VARCHAR2(120 CHAR),
 role VARCHAR2(10 CHAR) DEFAULT 'USER' NOT NULL CHECK(role IN ('USER','ADMIN')),
 no_show_count NUMBER(6) DEFAULT 0 NOT NULL CHECK(no_show_count>=0),
 member_grade VARCHAR2(30 CHAR) DEFAULT '일반' NOT NULL,
 created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL
)
/
CREATE TABLE item_category (
 category_id VARCHAR2(20 CHAR) PRIMARY KEY,major_name VARCHAR2(60 CHAR) NOT NULL,
 minor_name VARCHAR2(60 CHAR) NOT NULL,UNIQUE(major_name,minor_name)
)
/
CREATE TABLE transit_route (
 route_id VARCHAR2(20 CHAR) PRIMARY KEY, transport_mode VARCHAR2(20 CHAR) NOT NULL
 CHECK(transport_mode IN ('버스','지하철','기타')),route_number VARCHAR2(50 CHAR) NOT NULL,region VARCHAR2(100 CHAR)
)
/
CREATE TABLE storage_location (
 storage_id VARCHAR2(20 CHAR) PRIMARY KEY,name VARCHAR2(100 CHAR) NOT NULL,
 address VARCHAR2(240 CHAR) NOT NULL,phone VARCHAR2(30 CHAR),
 stored_count NUMBER(10) DEFAULT 0 NOT NULL CHECK(stored_count>=0)
)
/
CREATE TABLE found_item (
 item_id VARCHAR2(30 CHAR) PRIMARY KEY,member_id VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 route_id VARCHAR2(20 CHAR) REFERENCES transit_route(route_id),
 storage_id VARCHAR2(20 CHAR) NOT NULL REFERENCES storage_location(storage_id),
 category_id VARCHAR2(20 CHAR) NOT NULL REFERENCES item_category(category_id),
 title VARCHAR2(100 CHAR) NOT NULL, description VARCHAR2(900 CHAR) NOT NULL,color VARCHAR2(30 CHAR),
 found_date DATE NOT NULL,status VARCHAR2(20 CHAR) DEFAULT '보관중' NOT NULL
 CHECK(status IN ('보관중','이관중','반환완료','폐기')),
 updated_by VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,updated_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL
)
/
CREATE TABLE lost_report (
 report_id VARCHAR2(30 CHAR) PRIMARY KEY,member_id VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 category_id VARCHAR2(20 CHAR) NOT NULL REFERENCES item_category(category_id),
 route_id VARCHAR2(20 CHAR) REFERENCES transit_route(route_id),
 title VARCHAR2(100 CHAR) NOT NULL,description VARCHAR2(900 CHAR) NOT NULL,lost_date DATE NOT NULL,
 status VARCHAR2(20 CHAR) DEFAULT '찾는중' NOT NULL CHECK(status IN ('찾는중','매칭완료','취소')),
 created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL
)
/
CREATE TABLE transfer_history (
 item_id VARCHAR2(30 CHAR) REFERENCES found_item(item_id) ON DELETE CASCADE,
 transfer_seq NUMBER(10),transferred_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
 from_storage_id VARCHAR2(20 CHAR) NOT NULL REFERENCES storage_location(storage_id),
 to_storage_id VARCHAR2(20 CHAR) NOT NULL REFERENCES storage_location(storage_id),
 reason VARCHAR2(300 CHAR) NOT NULL,actor_id VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 PRIMARY KEY(item_id,transfer_seq),CHECK(from_storage_id<>to_storage_id),CHECK(transfer_seq>0)
)
/
CREATE TABLE item_audit (
 audit_id NUMBER(16) PRIMARY KEY,item_id VARCHAR2(30 CHAR) NOT NULL,
 operation VARCHAR2(10 CHAR) NOT NULL CHECK(operation IN ('INSERT','UPDATE','DELETE')),
 old_status VARCHAR2(20 CHAR),new_status VARCHAR2(20 CHAR),
 old_storage_id VARCHAR2(20 CHAR),new_storage_id VARCHAR2(20 CHAR),
 actor_id VARCHAR2(30 CHAR),changed_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL
)
/
CREATE TABLE return_record (
 return_id NUMBER(16) PRIMARY KEY,item_id VARCHAR2(30 CHAR) NOT NULL UNIQUE REFERENCES found_item(item_id),
 report_id VARCHAR2(30 CHAR) NOT NULL UNIQUE REFERENCES lost_report(report_id),
 recipient_id VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 actor_id VARCHAR2(30 CHAR) NOT NULL REFERENCES member_account(member_id),
 returned_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL
)
/
CREATE TABLE app_schema_version (version_no NUMBER(4) PRIMARY KEY,installed_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL)
/
CREATE SEQUENCE seq_found_item START WITH 10001 NOCACHE
/
CREATE SEQUENCE seq_lost_report START WITH 10001 NOCACHE
/
CREATE SEQUENCE seq_item_audit START WITH 1 NOCACHE
/
CREATE SEQUENCE seq_return_record START WITH 1 NOCACHE
/
CREATE INDEX ix_found_search ON found_item(status,found_date,category_id)
/
CREATE INDEX ix_found_storage ON found_item(storage_id,status)
/
CREATE INDEX ix_found_member ON found_item(member_id)
/
CREATE INDEX ix_found_route ON found_item(route_id)
/
CREATE INDEX ix_found_category ON found_item(category_id)
/
CREATE INDEX ix_report_match ON lost_report(category_id,status,lost_date)
/
CREATE INDEX ix_report_member ON lost_report(member_id)
/
CREATE INDEX ix_report_route ON lost_report(route_id)
/
CREATE INDEX ix_audit_item ON item_audit(item_id,changed_at)
/
CREATE INDEX ix_transfer_from ON transfer_history(from_storage_id)
/
CREATE INDEX ix_transfer_to ON transfer_history(to_storage_id)
/
