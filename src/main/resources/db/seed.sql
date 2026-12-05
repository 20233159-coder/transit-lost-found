-- Educational synthetic records. These are not live public agency data.

INSERT INTO member_account(member_id,password_hash,name,role,no_show_count) VALUES('admin','$2b$10$Mu/Js8fiE3ISRxZsSQ5vC.O2at9bLzuMuztIqkjgSsES3O641PCQ2','센터 관리자','ADMIN',0)
/

INSERT INTO member_account(member_id,password_hash,name,role,no_show_count) VALUES('user01','$2b$10$ii9F092T0jCovE4eZAJChex37S1PoIvH3vFahO.W1fdoOmThzvW/a','체험 회원','USER',0)
/

INSERT INTO member_account(member_id,password_hash,name,role,no_show_count) VALUES('user02','$2b$10$ii9F092T0jCovE4eZAJChex37S1PoIvH3vFahO.W1fdoOmThzvW/a','예시 회원 2','USER',1)
/

INSERT INTO member_account(member_id,password_hash,name,role,no_show_count) VALUES('user03','$2b$10$ii9F092T0jCovE4eZAJChex37S1PoIvH3vFahO.W1fdoOmThzvW/a','예시 회원 3','USER',2)
/

INSERT INTO item_category VALUES('C001','전자기기','스마트폰')
/

INSERT INTO item_category VALUES('C002','전자기기','무선이어폰')
/

INSERT INTO item_category VALUES('C003','소지품','지갑')
/

INSERT INTO item_category VALUES('C004','소지품','가방')
/

INSERT INTO item_category VALUES('C005','생활용품','우산')
/

INSERT INTO item_category VALUES('C006','생활용품','의류')
/

INSERT INTO transit_route VALUES('B110','버스','110-1번','부산광역시')
/

INSERT INTO transit_route VALUES('B80','버스','80번','부산광역시')
/

INSERT INTO transit_route VALUES('M1','지하철','1호선','부산광역시')
/

INSERT INTO transit_route VALUES('M2','지하철','2호선','부산광역시')
/

INSERT INTO storage_location(storage_id,name,address,phone) VALUES('L001','서면역 통합 유실물센터','부산광역시 부산진구 중앙대로 730','051-000-0000')
/

INSERT INTO storage_location(storage_id,name,address,phone) VALUES('L002','연산동 공용 차고지','부산광역시 연제구 중앙대로 1000','051-000-0000')
/

INSERT INTO storage_location(storage_id,name,address,phone) VALUES('L003','부산역 유실물센터','부산광역시 동구 중앙대로 206','051-000-0000')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1001','user01','B110','L001','C001','블루 케이스 스마트폰','파란색 실리콘 케이스. 버스 뒷좌석에서 발견한 예시 물품입니다.','파랑',DATE '2026-05-11','보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1002','user02','M1','L003','C004','회색 캔버스 가방','손잡이에 작은 별 모양 장식이 달린 예시 가방입니다.','회색',TRUNC(SYSDATE)-12,'반환완료','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1003','user03','B80','L001','C003','블랙 반지갑','작은 은색 로고가 있는 검정 반지갑. 신분증 정보는 수집하지 않습니다.','검정',TRUNC(SYSDATE)-20,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1004','user01','M2','L001','C002','화이트 무선이어폰','흰색 충전 케이스, 뚜껑에 하늘색 스티커가 있습니다.','흰색',TRUNC(SYSDATE)-3,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1005','user02','B110','L001','C005','네이비 장우산','자동 펼침 버튼이 있는 남색 장우산입니다.','남색',DATE '2026-05-18','보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1006','user03','M1','L001','C004','브라운 숄더백','지퍼에 둥근 고리가 있는 갈색 숄더백입니다.','갈색',TRUNC(SYSDATE)-200,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1007','user01','M2','L001','C001','실버 스마트폰','투명 케이스와 손목 스트랩이 달린 은색 스마트폰입니다.','은색',TRUNC(SYSDATE),'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1008','user02','B110','L002','C003','그린 카드지갑','카드 수납 공간이 세 칸인 초록색 카드지갑입니다.','초록',TRUNC(SYSDATE)-1,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1009','user03','B80','L002','C004','아이보리 에코백','책 두 권이 들어 있는 무지 에코백입니다.','아이보리',TRUNC(SYSDATE)-2,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1010','user01','M1','L003','C005','투명 비닐우산','흰색 손잡이의 투명 비닐우산입니다.','투명',TRUNC(SYSDATE)-2,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1011','user02','M1','L003','C002','블랙 무선이어폰','검정색 충전 케이스에 빨간 고리가 있습니다.','검정',TRUNC(SYSDATE)-4,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1012','user03','B110','L002','C006','베이지 니트 머플러','양끝에 술 장식이 있는 베이지색 머플러입니다.','베이지',TRUNC(SYSDATE)-5,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1013','user01','M2','L001','C003','핑크 지퍼지갑','앞면에 꽃무늬 자수가 있는 분홍색 지갑입니다.','분홍',TRUNC(SYSDATE)-6,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1014','user02','B80','L002','C001','퍼플 스마트폰','보라색 뒷면과 투명 케이스의 스마트폰입니다.','보라',TRUNC(SYSDATE)-7,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1015','user03','M2','L001','C004','네이비 백팩','앞주머니에 작은 인형이 달린 남색 배낭입니다.','남색',TRUNC(SYSDATE)-8,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1016','user01','M1','L003','C006','블랙 버킷햇','접어서 보관할 수 있는 검정색 모자입니다.','검정',TRUNC(SYSDATE)-9,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1017','user02','B80','L002','C005','옐로우 접이식 우산','노란색 파우치에 담긴 3단 우산입니다.','노랑',TRUNC(SYSDATE)-10,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1018','user03','B110','L002','C002','민트 이어폰 케이스','민트색 보호 커버가 씌워진 무선이어폰입니다.','민트',TRUNC(SYSDATE)-11,'보관중','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1019','user01','M2','L001','C003','브라운 장지갑','단추 잠금 방식의 갈색 장지갑입니다.','갈색',TRUNC(SYSDATE)-15,'반환완료','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1020','user02','B80','L002','C005','체크무늬 우산','빨간 체크무늬 장우산입니다.','빨강',TRUNC(SYSDATE)-210,'폐기','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1021','user03','M1','L003','C006','그레이 후드 집업','왼쪽 소매에 작은 패치가 달려 있습니다.','회색',TRUNC(SYSDATE)-14,'반환완료','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1022','user01','M2','L001','C001','레드 케이스 스마트폰','빨간색 하드 케이스의 스마트폰입니다.','빨강',TRUNC(SYSDATE)-18,'반환완료','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1023','user02','B110','L002','C004','낡은 운동가방','이름표가 없는 검정 운동가방입니다.','검정',TRUNC(SYSDATE)-230,'폐기','admin')
/

INSERT INTO found_item(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by) VALUES('F1024','user03','M2','L001','C006','스트라이프 목도리','파랑과 흰색 줄무늬의 목도리입니다.','파랑',TRUNC(SYSDATE)-16,'보관중','admin')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1001','user01','C001','B110','블루 케이스 스마트폰을 찾습니다','파란 실리콘 케이스가 씌워져 있습니다.',DATE '2026-05-10','찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1002','user02','C003','B80','검정 반지갑을 잃어버렸어요','은색 로고가 있는 검정색 반지갑입니다.',TRUNC(SYSDATE)-21,'찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1003','user01','C002','M2','화이트 무선이어폰을 찾습니다','케이스에 하늘색 스티커가 있습니다.',TRUNC(SYSDATE)-4,'찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1004','user03','C004','B80','아이보리 에코백 분실','책이 들어 있는 무지 에코백입니다.',TRUNC(SYSDATE)-3,'찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1005','user03','C006','M1','검정 모자를 찾습니다','접이식 버킷햇입니다.',TRUNC(SYSDATE)-10,'찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R1006','user02','C005','M1','투명 우산 분실','흰색 손잡이 우산입니다.',TRUNC(SYSDATE)-3,'찾는중')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R2001','user01','C004','M1','회색 가방 반환 신고','반환 시연이 완료된 가상 신고입니다.',TRUNC(SYSDATE)-13,'매칭완료')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R2002','user02','C003','M2','장지갑 반환 신고','반환 시연이 완료된 가상 신고입니다.',TRUNC(SYSDATE)-16,'매칭완료')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R2003','user03','C006','M1','후드 집업 반환 신고','반환 시연이 완료된 가상 신고입니다.',TRUNC(SYSDATE)-15,'매칭완료')
/

INSERT INTO lost_report(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES('R2004','user01','C001','M2','스마트폰 반환 신고','반환 시연이 완료된 가상 신고입니다.',TRUNC(SYSDATE)-19,'매칭완료')
/

INSERT INTO return_record(return_id,item_id,report_id,recipient_id,actor_id) VALUES(seq_return_record.NEXTVAL,'F1002','R2001','user01','admin')
/

INSERT INTO return_record(return_id,item_id,report_id,recipient_id,actor_id) VALUES(seq_return_record.NEXTVAL,'F1019','R2002','user02','admin')
/

INSERT INTO return_record(return_id,item_id,report_id,recipient_id,actor_id) VALUES(seq_return_record.NEXTVAL,'F1021','R2003','user03','admin')
/

INSERT INTO return_record(return_id,item_id,report_id,recipient_id,actor_id) VALUES(seq_return_record.NEXTVAL,'F1022','R2004','user01','admin')
/

INSERT INTO transfer_history(item_id,transfer_seq,transferred_at,from_storage_id,to_storage_id,reason,actor_id) VALUES('F1003',1,SYSTIMESTAMP-INTERVAL '1' DAY,'L002','L001','통합 센터 보관 이관 (가상 시연 기록)','admin')
/

INSERT INTO transfer_history(item_id,transfer_seq,transferred_at,from_storage_id,to_storage_id,reason,actor_id) VALUES('F1004',1,SYSTIMESTAMP-INTERVAL '1' DAY,'L003','L001','통합 센터 보관 이관 (가상 시연 기록)','admin')
/
