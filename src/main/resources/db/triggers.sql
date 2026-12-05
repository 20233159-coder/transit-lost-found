CREATE OR REPLACE TRIGGER trg_member_grade
BEFORE INSERT OR UPDATE OF no_show_count,role ON member_account
FOR EACH ROW
BEGIN
 IF :NEW.role='ADMIN' THEN :NEW.member_grade:='관리자';
 ELSIF :NEW.no_show_count>=2 THEN :NEW.member_grade:='경고(노쇼2회)';
 ELSIF :NEW.no_show_count=1 THEN :NEW.member_grade:='주의(노쇼1회)';
 ELSE :NEW.member_grade:='일반'; END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_found_validate
BEFORE INSERT OR UPDATE ON found_item
FOR EACH ROW
BEGIN
 IF TRUNC(:NEW.found_date)>TRUNC(SYSDATE) THEN
  raise_application_error(-20010,'습득일은 오늘 이후일 수 없습니다.');
 END IF;
 IF UPDATING AND :OLD.status IN ('반환완료','폐기') THEN
  raise_application_error(-20011,'처리가 완료된 물품은 수정할 수 없습니다.');
 END IF;
 :NEW.updated_at:=SYSTIMESTAMP;
END;
/
CREATE OR REPLACE TRIGGER trg_report_validate
BEFORE INSERT OR UPDATE ON lost_report
FOR EACH ROW
BEGIN
 IF TRUNC(:NEW.lost_date)>TRUNC(SYSDATE) THEN
  raise_application_error(-20012,'분실일은 오늘 이후일 수 없습니다.');
 END IF;
 IF UPDATING AND :OLD.status IN ('매칭완료','취소') THEN
  raise_application_error(-20013,'완료 또는 취소된 신고는 변경할 수 없습니다.');
 END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_found_inventory
AFTER INSERT OR DELETE OR UPDATE OF status,storage_id ON found_item
FOR EACH ROW
BEGIN
 IF DELETING OR UPDATING THEN
  IF :OLD.status='보관중' THEN
   UPDATE storage_location SET stored_count=stored_count-1 WHERE storage_id=:OLD.storage_id;
  END IF;
 END IF;
 IF INSERTING OR UPDATING THEN
  IF :NEW.status='보관중' THEN
   UPDATE storage_location SET stored_count=stored_count+1 WHERE storage_id=:NEW.storage_id;
  END IF;
 END IF;
END;
/
CREATE OR REPLACE TRIGGER trg_found_audit
AFTER INSERT OR UPDATE OR DELETE ON found_item
FOR EACH ROW
DECLARE v_operation VARCHAR2(10);v_actor VARCHAR2(30);
BEGIN
 IF INSERTING THEN v_operation:='INSERT';v_actor:=:NEW.updated_by;
 ELSIF UPDATING THEN v_operation:='UPDATE';v_actor:=:NEW.updated_by;
 ELSE v_operation:='DELETE';v_actor:=SYS_CONTEXT('USERENV','CLIENT_IDENTIFIER');
  IF v_actor IS NULL THEN v_actor:=:OLD.updated_by;END IF;
 END IF;
 INSERT INTO item_audit(audit_id,item_id,operation,old_status,new_status,old_storage_id,new_storage_id,actor_id)
 VALUES(seq_item_audit.NEXTVAL,COALESCE(:NEW.item_id,:OLD.item_id),v_operation,:OLD.status,:NEW.status,:OLD.storage_id,:NEW.storage_id,v_actor);
END;
/
