CREATE OR REPLACE PROCEDURE sp_transfer_item(
 p_item_id IN VARCHAR2,p_to_storage_id IN VARCHAR2,p_reason IN VARCHAR2,p_actor_id IN VARCHAR2)
AS
 v_status found_item.status%TYPE;v_from found_item.storage_id%TYPE;v_seq NUMBER;v_count NUMBER;
BEGIN
 SELECT COUNT(*) INTO v_count FROM member_account WHERE member_id=p_actor_id AND role='ADMIN';
 IF v_count<>1 THEN raise_application_error(-20001,'관리자 권한이 필요합니다.'); END IF;
 IF p_reason IS NULL OR LENGTH(TRIM(p_reason))=0 THEN raise_application_error(-20002,'이관 사유를 입력하세요.');END IF;
 SELECT status,storage_id INTO v_status,v_from FROM found_item WHERE item_id=p_item_id FOR UPDATE WAIT 5;
 IF v_status<>'보관중' THEN raise_application_error(-20003,'보관 중인 물품만 이관할 수 있습니다.');END IF;
 IF p_to_storage_id IS NULL OR v_from=p_to_storage_id THEN raise_application_error(-20004,'서로 다른 도착 보관소를 선택하세요.');END IF;
 SELECT COUNT(*) INTO v_count FROM storage_location WHERE storage_id=p_to_storage_id;
 IF v_count<>1 THEN raise_application_error(-20005,'도착 보관소가 존재하지 않습니다.');END IF;
 FOR s IN (SELECT storage_id FROM storage_location WHERE storage_id IN (v_from,p_to_storage_id) ORDER BY storage_id FOR UPDATE WAIT 5) LOOP
  NULL;
 END LOOP;
 SELECT NVL(MAX(transfer_seq),0)+1 INTO v_seq FROM transfer_history WHERE item_id=p_item_id;
 INSERT INTO transfer_history(item_id,transfer_seq,from_storage_id,to_storage_id,reason,actor_id)
 VALUES(p_item_id,v_seq,v_from,p_to_storage_id,TRIM(p_reason),p_actor_id);
 UPDATE found_item SET storage_id=p_to_storage_id,updated_by=p_actor_id WHERE item_id=p_item_id;
EXCEPTION WHEN NO_DATA_FOUND THEN raise_application_error(-20006,'물품이 존재하지 않습니다.');
END;
/
CREATE OR REPLACE PROCEDURE sp_return_item(p_item_id IN VARCHAR2,p_report_id IN VARCHAR2,p_actor_id IN VARCHAR2)
AS
 v_status found_item.status%TYPE;v_cat found_item.category_id%TYPE;v_date DATE;
 v_rstatus lost_report.status%TYPE;v_rcat lost_report.category_id%TYPE;v_rdate DATE;
 v_recipient lost_report.member_id%TYPE;v_count NUMBER;
BEGIN
 SELECT COUNT(*) INTO v_count FROM member_account WHERE member_id=p_actor_id AND role='ADMIN';
 IF v_count<>1 THEN raise_application_error(-20001,'관리자 권한이 필요합니다.');END IF;
 SELECT status,category_id,found_date INTO v_status,v_cat,v_date FROM found_item WHERE item_id=p_item_id FOR UPDATE WAIT 5;
 SELECT status,category_id,lost_date,member_id INTO v_rstatus,v_rcat,v_rdate,v_recipient
 FROM lost_report WHERE report_id=p_report_id FOR UPDATE WAIT 5;
 IF v_status<>'보관중' OR v_rstatus<>'찾는중' THEN raise_application_error(-20020,'이미 처리되었거나 반환할 수 없는 상태입니다.');END IF;
 IF v_cat<>v_rcat OR TRUNC(v_rdate)>TRUNC(v_date) THEN raise_application_error(-20021,'카테고리 또는 분실·습득 날짜가 일치하지 않습니다.');END IF;
 INSERT INTO return_record(return_id,item_id,report_id,recipient_id,actor_id)
 VALUES(seq_return_record.NEXTVAL,p_item_id,p_report_id,v_recipient,p_actor_id);
 UPDATE found_item SET status='반환완료',updated_by=p_actor_id WHERE item_id=p_item_id;
 UPDATE lost_report SET status='매칭완료' WHERE report_id=p_report_id;
EXCEPTION WHEN NO_DATA_FOUND THEN raise_application_error(-20006,'물품 또는 신고가 존재하지 않습니다.');
END;
/
CREATE OR REPLACE PROCEDURE sp_dispose_item(p_item_id IN VARCHAR2,p_actor_id IN VARCHAR2)
AS v_status found_item.status%TYPE;v_date DATE;v_count NUMBER;
BEGIN
 SELECT COUNT(*) INTO v_count FROM member_account WHERE member_id=p_actor_id AND role='ADMIN';
 IF v_count<>1 THEN raise_application_error(-20001,'관리자 권한이 필요합니다.');END IF;
 SELECT status,found_date INTO v_status,v_date FROM found_item WHERE item_id=p_item_id FOR UPDATE WAIT 5;
 IF v_status<>'보관중' OR TRUNC(v_date)>TRUNC(SYSDATE)-180 THEN
  raise_application_error(-20030,'보관 기간이 180일 이상인 보관 물품만 폐기할 수 있습니다.');END IF;
 UPDATE found_item SET status='폐기',updated_by=p_actor_id WHERE item_id=p_item_id;
EXCEPTION WHEN NO_DATA_FOUND THEN raise_application_error(-20006,'물품이 존재하지 않습니다.');
END;
/
CREATE OR REPLACE PROCEDURE sp_rebuild_inventory(p_actor_id IN VARCHAR2,p_changed OUT NUMBER)
AS v_count NUMBER;v_lock NUMBER;
BEGIN
 SELECT COUNT(*) INTO v_count FROM member_account WHERE member_id=p_actor_id AND role='ADMIN';
 IF v_count<>1 THEN raise_application_error(-20001,'관리자 권한이 필요합니다.');END IF;
 LOCK TABLE found_item IN SHARE ROW EXCLUSIVE MODE;
 UPDATE storage_location s SET stored_count=(SELECT COUNT(*) FROM found_item f WHERE f.storage_id=s.storage_id AND f.status='보관중');
 p_changed:=SQL%ROWCOUNT;
END;
/
CREATE OR REPLACE PROCEDURE sp_record_noshow(p_member_id IN VARCHAR2,p_actor_id IN VARCHAR2)
AS v_count NUMBER;
BEGIN
 SELECT COUNT(*) INTO v_count FROM member_account WHERE member_id=p_actor_id AND role='ADMIN';
 IF v_count<>1 THEN raise_application_error(-20001,'관리자 권한이 필요합니다.');END IF;
 UPDATE member_account SET no_show_count=no_show_count+1 WHERE member_id=p_member_id AND role='USER';
 IF SQL%ROWCOUNT<>1 THEN raise_application_error(-20040,'일반 회원이 존재하지 않습니다.');END IF;
END;
/
