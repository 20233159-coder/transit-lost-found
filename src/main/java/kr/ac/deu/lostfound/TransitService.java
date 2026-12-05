package kr.ac.deu.lostfound;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TransitService {
    private final JdbcTemplate jdbc;
    static final String ITEM_SELECT = """
        SELECT f.item_id "id",f.title "title",f.description "description",f.color "color",
               TO_CHAR(f.found_date,'YYYY-MM-DD') "foundDate",f.status "status",
               c.category_id "categoryId",c.major_name "major",c.minor_name "minor",
               r.route_id "routeId",r.route_number "routeNumber",r.transport_mode "mode",
               s.storage_id "storageId",s.name "storageName",s.address "storageAddress",s.phone "storagePhone",
               TO_CHAR(f.created_at,'YYYY-MM-DD"T"HH24:MI:SS') "createdAt",
               TO_CHAR(f.updated_at,'YYYY-MM-DD"T"HH24:MI:SS') "updatedAt"
          FROM FOUND_ITEM f JOIN ITEM_CATEGORY c ON c.category_id=f.category_id
          JOIN STORAGE_LOCATION s ON s.storage_id=f.storage_id
          LEFT JOIN TRANSIT_ROUTE r ON r.route_id=f.route_id
        """;
    static final String REPORT_SELECT = """
        SELECT l.report_id "id",l.member_id "memberId",m.name "memberName",l.title "title",
               l.description "description",TO_CHAR(l.lost_date,'YYYY-MM-DD') "lostDate",l.status "status",
               c.category_id "categoryId",c.major_name "major",c.minor_name "minor",
               r.route_id "routeId",r.route_number "routeNumber"
          FROM LOST_REPORT l JOIN MEMBER_ACCOUNT m ON m.member_id=l.member_id
          JOIN ITEM_CATEGORY c ON c.category_id=l.category_id
          LEFT JOIN TRANSIT_ROUTE r ON r.route_id=l.route_id
        """;
    static final String AUDIT_SELECT = """
        SELECT audit_id "id",item_id "itemId",operation "operation",old_status "oldStatus",new_status "newStatus",
               old_storage_id "oldStorageId",new_storage_id "newStorageId",actor_id "actorId",
               TO_CHAR(changed_at,'YYYY-MM-DD"T"HH24:MI:SS') "changedAt" FROM ITEM_AUDIT
        """;

    public TransitService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String,Object> session(String username, boolean admin, String csrf) {
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("authenticated", username != null);
        result.put("username", username);
        result.put("displayName", username == null ? null : jdbc.queryForObject("SELECT name FROM MEMBER_ACCOUNT WHERE member_id=?", String.class, username));
        result.put("role", username == null ? null : admin ? "ADMIN" : "USER");
        result.put("csrfToken", csrf);
        return result;
    }

    public Map<String,Object> lookups() {
        return Map.of("categories", rows("SELECT category_id \"id\",major_name \"major\",minor_name \"minor\" FROM ITEM_CATEGORY ORDER BY category_id"),
                "routes", rows("SELECT route_id \"id\",transport_mode \"mode\",route_number \"number\",region \"region\" FROM TRANSIT_ROUTE ORDER BY route_id"),
                "storages", rows("SELECT storage_id \"id\",name \"name\",address \"address\",phone \"phone\",stored_count \"storedCount\" FROM STORAGE_LOCATION ORDER BY storage_id"));
    }

    public Map<String,Object> dashboard() {
        Map<String,Object> result = one("""
            SELECT COUNT(*) "total",NVL(SUM(CASE WHEN status='보관중' THEN 1 ELSE 0 END),0) "stored",
              NVL(SUM(CASE WHEN status='반환완료' THEN 1 ELSE 0 END),0) "returned",
              NVL(SUM(CASE WHEN status='보관중' AND found_date<=TRUNC(SYSDATE)-180 THEN 1 ELSE 0 END),0) "longTerm",
              NVL(ROUND(100*SUM(CASE WHEN status='반환완료' THEN 1 ELSE 0 END)/NULLIF(COUNT(*),0),1),0) "returnRate"
              FROM FOUND_ITEM
            """);
        result.put("byMode", rows("SELECT r.transport_mode \"mode\",COUNT(*) \"count\" FROM FOUND_ITEM f JOIN TRANSIT_ROUTE r ON r.route_id=f.route_id GROUP BY r.transport_mode ORDER BY COUNT(*) DESC,r.transport_mode"));
        result.put("recent", rows(ITEM_SELECT + " ORDER BY f.found_date DESC,f.item_id DESC FETCH FIRST 6 ROWS ONLY"));
        return result;
    }

    public Map<String,Object> items(Map<String,String> params) {
        int page = integer(params.getOrDefault("page", "0"), 0, 100000, "페이지");
        int size = integer(params.getOrDefault("size", "12"), 1, 60, "페이지 크기");
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        String query = params.get("q");
        if (hasText(query)) {
            if (query.length() > 100) throw ApiException.badRequest("검색어는 100자 이내로 입력해 주세요.");
            String pattern = "%" + query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            where.append(" AND (LOWER(f.title) LIKE LOWER(?) ESCAPE '\\' OR LOWER(f.description) LIKE LOWER(?) ESCAPE '\\')");
            args.add(pattern); args.add(pattern);
        }
        addFilter(where,args,params,"categoryId","f.category_id");
        addFilter(where,args,params,"routeId","f.route_id");
        addFilter(where,args,params,"storageId","f.storage_id");
        addFilter(where,args,params,"mode","r.transport_mode");
        if (hasText(params.get("status")) && !Set.of("보관중","이관중","반환완료","폐기").contains(params.get("status"))) throw ApiException.badRequest("올바른 처리 상태를 선택해 주세요.");
        addFilter(where,args,params,"status","f.status");
        LocalDate from = date(params.get("from"));
        LocalDate to = date(params.get("to"));
        if (from != null && to != null && from.isAfter(to)) throw ApiException.badRequest("시작일은 종료일 이전이어야 합니다.");
        if (from != null) { where.append(" AND f.found_date>=?"); args.add(java.sql.Date.valueOf(from)); }
        if (to != null) { where.append(" AND f.found_date<?"); args.add(java.sql.Date.valueOf(to.plusDays(1))); }
        String countSql = "SELECT COUNT(*) FROM FOUND_ITEM f LEFT JOIN TRANSIT_ROUTE r ON r.route_id=f.route_id" + where;
        Long total = jdbc.queryForObject(countSql, Long.class,args.toArray());
        List<Object> paged = new ArrayList<>(args); paged.add(page * size); paged.add(size);
        return Map.of("items", rows(ITEM_SELECT + where + " ORDER BY f.found_date DESC,f.item_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",paged.toArray()),
                "total",total == null ? 0 : total,"page",page,"size",size);
    }

    public Map<String,Object> item(String id, boolean admin) {
        Map<String,Object> item = one(ITEM_SELECT + " WHERE f.item_id=?",id);
        var transfers = rows("""
            SELECT h.item_id "itemId",h.transfer_seq "sequence",TO_CHAR(h.transferred_at,'YYYY-MM-DD"T"HH24:MI:SS') "transferredAt",
                   s1.name "fromStorage",s2.name "toStorage",h.reason "reason",h.actor_id "actorId"
              FROM TRANSFER_HISTORY h JOIN STORAGE_LOCATION s1 ON s1.storage_id=h.from_storage_id
              JOIN STORAGE_LOCATION s2 ON s2.storage_id=h.to_storage_id WHERE h.item_id=? ORDER BY h.transfer_seq
            """,id);
        if (!admin) transfers.forEach(row -> row.remove("actorId"));
        return Map.of("item",item,"transfers",transfers,"audit",admin ? rows(AUDIT_SELECT + " WHERE item_id=? ORDER BY audit_id",id) : List.of());
    }

    @Transactional
    public Map<String,Object> createItem(Requests.Item body, String actor) {
        if (!hasText(body.storageId())) throw ApiException.badRequest("보관소를 선택해 주세요.");
        validateDate(body.foundDate());
        String id = "F" + jdbc.queryForObject("SELECT SEQ_FOUND_ITEM.NEXTVAL FROM dual",Long.class);
        jdbc.update("""
            INSERT INTO FOUND_ITEM(item_id,member_id,route_id,storage_id,category_id,title,description,color,found_date,status,updated_by)
            VALUES(?,?,?,?,?,?,?,?,?,'보관중',?)
            """,id,actor,blankNull(body.routeId()),body.storageId(),body.categoryId(),body.title().trim(),body.description().trim(),blankNull(body.color()),java.sql.Date.valueOf(body.foundDate()),actor);
        return Map.of("id",id,"message","습득물이 등록되었습니다. 재고 집계와 변경 이력이 자동 반영되었습니다.");
    }

    @Transactional
    public Map<String,Object> updateItem(String id, Requests.Item body, String actor) {
        validateDate(body.foundDate());
        int changed = jdbc.update("UPDATE FOUND_ITEM SET title=?,description=?,color=?,category_id=?,route_id=?,found_date=?,updated_by=?,updated_at=SYSTIMESTAMP WHERE item_id=?",
                body.title().trim(),body.description().trim(),blankNull(body.color()),body.categoryId(),blankNull(body.routeId()),java.sql.Date.valueOf(body.foundDate()),actor,id);
        if (changed == 0) throw ApiException.notFound();
        return Map.of("message","물품 정보가 수정되었습니다.");
    }

    @Transactional
    public Map<String,Object> deleteItem(String id, String actor) {
        Map<String,Object> found = one("SELECT status \"status\" FROM FOUND_ITEM WHERE item_id=? FOR UPDATE",id);
        if (!"보관중".equals(found.get("status"))) throw ApiException.conflict("현재 보관 중인 물품만 삭제할 수 있습니다.");
        int histories = jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM TRANSFER_HISTORY WHERE item_id=?)+(SELECT COUNT(*) FROM RETURN_RECORD WHERE item_id=?) FROM dual",Integer.class,id,id);
        if (histories > 0) throw ApiException.conflict("이관 또는 반환 이력이 있는 물품은 삭제할 수 없습니다.");
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (CallableStatement setActor = connection.prepareCall("{call DBMS_SESSION.SET_IDENTIFIER(?)}")) {
                setActor.setString(1,actor); setActor.execute();
            }
            try (var delete = connection.prepareStatement("DELETE FROM FOUND_ITEM WHERE item_id=?")) {
                delete.setString(1,id); delete.executeUpdate();
            } finally {
                try (CallableStatement clearActor = connection.prepareCall("{call DBMS_SESSION.CLEAR_IDENTIFIER()}")) { clearActor.execute(); }
            }
            return null;
        });
        return Map.of("message","물품을 삭제했습니다. 삭제 이력은 감사 기록에 보존됩니다.");
    }

    @Transactional
    public Map<String,Object> transfer(String id, Requests.Transfer body, String actor) {
        call("SP_TRANSFER_ITEM",id,body.toStorageId(),body.reason().trim(),actor);
        return Map.of("message","보관소 이관이 완료되었습니다. 이관 이력과 재고가 반영되었습니다.");
    }

    @Transactional
    public Map<String,Object> returnItem(String id, Requests.Return body, String actor) {
        call("SP_RETURN_ITEM",id,body.reportId(),actor);
        return Map.of("message","반환을 완료하고 연결된 분실 신고를 매칭 완료로 변경했습니다.");
    }

    @Transactional
    public Map<String,Object> dispose(String id, String actor) {
        call("SP_DISPOSE_ITEM",id,actor);
        return Map.of("message","180일 이상 보관한 물품을 폐기 처리했습니다.");
    }

    public Map<String,Object> reports(String actor, boolean admin) {
        return Map.of("items", rows(REPORT_SELECT + (admin ? "" : " WHERE l.member_id=?") + " ORDER BY l.created_at DESC,l.report_id DESC",admin ? new Object[]{} : new Object[]{actor}));
    }

    @Transactional
    public Map<String,Object> createReport(Requests.Report body, String actor) {
        validateDate(body.lostDate());
        String id = "R" + jdbc.queryForObject("SELECT SEQ_LOST_REPORT.NEXTVAL FROM dual",Long.class);
        jdbc.update("INSERT INTO LOST_REPORT(report_id,member_id,category_id,route_id,title,description,lost_date,status) VALUES(?,?,?,?,?,?,?,'찾는중')",
                id,actor,body.categoryId(),blankNull(body.routeId()),body.title().trim(),body.description().trim(),java.sql.Date.valueOf(body.lostDate()));
        return Map.of("id",id,"message","분실 신고가 등록되었습니다. 매칭 후보를 확인해 보세요.");
    }

    @Transactional
    public Map<String,Object> cancelReport(String id, String actor, boolean admin) {
        var report = one("SELECT member_id \"memberId\",status \"status\" FROM LOST_REPORT WHERE report_id=? FOR UPDATE",id);
        if (!admin && !actor.equals(report.get("memberId"))) throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN,"본인의 신고만 취소할 수 있습니다.");
        if (!"찾는중".equals(report.get("status"))) throw ApiException.conflict("찾는 중인 신고만 취소할 수 있습니다.");
        jdbc.update("UPDATE LOST_REPORT SET status='취소' WHERE report_id=?",id);
        return Map.of("message","분실 신고가 취소되었습니다.");
    }

    public Map<String,Object> matches(String actor, boolean admin) {
        String sql = """
            SELECT l.report_id "reportId",f.item_id "itemId",l.title "reportTitle",f.title "itemTitle",
                   TO_CHAR(l.lost_date,'YYYY-MM-DD') "lostDate",TO_CHAR(f.found_date,'YYYY-MM-DD') "foundDate",
                   c.minor_name "minor",s.name "storageName",r.route_number "routeNumber",f.description "description"
              FROM LOST_REPORT l JOIN FOUND_ITEM f ON f.category_id=l.category_id
              JOIN ITEM_CATEGORY c ON c.category_id=l.category_id JOIN STORAGE_LOCATION s ON s.storage_id=f.storage_id
              LEFT JOIN TRANSIT_ROUTE r ON r.route_id=f.route_id
             WHERE l.status='찾는중' AND f.status='보관중' AND l.lost_date<=f.found_date
            """;
        if (!admin) sql += " AND l.member_id=?";
        return Map.of("items",rows(sql + " ORDER BY l.report_id,f.found_date DESC,f.item_id",admin ? new Object[]{} : new Object[]{actor}));
    }

    public Map<String,Object> me(String actor) {
        return Map.of("member",one("SELECT member_id \"id\",name \"name\",member_grade \"grade\",no_show_count \"noShowCount\" FROM MEMBER_ACCOUNT WHERE member_id=?",actor),
                "lostCount",jdbc.queryForObject("SELECT COUNT(*) FROM LOST_REPORT WHERE member_id=?",Integer.class,actor),
                "foundCount",jdbc.queryForObject("SELECT COUNT(*) FROM FOUND_ITEM WHERE member_id=?",Integer.class,actor),
                "reports",rows(REPORT_SELECT + " WHERE l.member_id=? ORDER BY l.created_at DESC,l.report_id DESC",actor),
                "foundItems",rows(ITEM_SELECT + " WHERE f.member_id=? ORDER BY f.created_at DESC,f.item_id DESC",actor));
    }

    public Map<String,Object> storages() {
        return Map.of("items",rows("""
            SELECT s.storage_id "id",s.name "name",s.address "address",s.phone "phone",s.stored_count "storedCount",
                   (SELECT COUNT(*) FROM FOUND_ITEM f WHERE f.storage_id=s.storage_id AND f.status='보관중') "actualCount",
                   (SELECT COUNT(*) FROM FOUND_ITEM f WHERE f.storage_id=s.storage_id AND f.status='반환완료') "returnedCount"
              FROM STORAGE_LOCATION s ORDER BY s.storage_id
            """));
    }

    public Map<String,Object> audit() { return Map.of("items",rows(AUDIT_SELECT + " ORDER BY audit_id DESC FETCH FIRST 100 ROWS ONLY")); }

    @Transactional
    public Map<String,Object> rebuildInventory(String actor) {
        Integer changed = jdbc.execute((ConnectionCallback<Integer>) connection -> {
            try (CallableStatement statement = connection.prepareCall("{call SP_REBUILD_INVENTORY(?,?)}")) {
                statement.setString(1,actor); statement.registerOutParameter(2,Types.NUMERIC); statement.execute(); return statement.getInt(2);
            }
        });
        return Map.of("message","보관소 재고를 실제 보관 물품 수와 대조해 재계산했습니다.","changed",changed == null ? 0 : changed);
    }

    @Transactional
    public Map<String,Object> noShow(String member, String actor) {
        call("SP_RECORD_NOSHOW",member,actor);
        return Map.of("message","노쇼 이력을 기록하고 회원 등급을 자동 갱신했습니다.");
    }

    public Map<String,Object> database() {
        Map<String,Object> result = jdbc.execute((ConnectionCallback<Map<String,Object>>) connection -> {
            Map<String,Object> info = new LinkedHashMap<>();
            info.put("databaseProduct",connection.getMetaData().getDatabaseProductName());
            info.put("databaseVersion",connection.getMetaData().getDatabaseProductVersion());
            info.put("schema",connection.getSchema()); return info;
        });
        List<Map<String,Object>> tables = new ArrayList<>();
        for (String name : List.of("MEMBER_ACCOUNT","ITEM_CATEGORY","TRANSIT_ROUTE","STORAGE_LOCATION","FOUND_ITEM","LOST_REPORT","TRANSFER_HISTORY","ITEM_AUDIT","RETURN_RECORD","APP_SCHEMA_VERSION")) {
            tables.add(Map.of("name",name,"count",jdbc.queryForObject("SELECT COUNT(*) FROM " + name,Long.class)));
        }
        result.put("tables",tables);
        result.put("objects",rows("SELECT object_name \"name\",object_type \"type\",status \"status\" FROM USER_OBJECTS WHERE object_type IN ('PROCEDURE','TRIGGER','SEQUENCE','TABLE') ORDER BY object_type,object_name"));
        result.put("errors",rows("SELECT name \"name\",type \"type\",line \"line\",text \"text\" FROM USER_ERRORS WHERE attribute='ERROR' ORDER BY name,sequence"));
        result.put("inventoryConsistent",jdbc.queryForObject("SELECT COUNT(*) FROM STORAGE_LOCATION s WHERE s.stored_count<>(SELECT COUNT(*) FROM FOUND_ITEM f WHERE f.storage_id=s.storage_id AND f.status='보관중')",Integer.class) == 0);
        return result;
    }

    private void call(String procedure, String... arguments) {
        String placeholders = String.join(",",java.util.Collections.nCopies(arguments.length,"?"));
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (CallableStatement statement = connection.prepareCall("{call " + procedure + "(" + placeholders + ")}")) {
                for (int i=0;i<arguments.length;i++) statement.setString(i+1,arguments[i]);
                statement.execute(); return null;
            }
        });
    }

    List<Map<String,Object>> rows(String sql, Object... args) {
        return jdbc.query(sql, (rs,row) -> mapRow(rs),args);
    }

    Map<String,Object> one(String sql, Object... args) {
        var found = rows(sql,args);
        if (found.isEmpty()) throw ApiException.notFound();
        return found.getFirst();
    }

    static Map<String,Object> mapRow(ResultSet rs) throws SQLException {
        Map<String,Object> row = new LinkedHashMap<>();
        var metadata = rs.getMetaData();
        for (int column=1;column<=metadata.getColumnCount();column++) {
            Object value = rs.getObject(column);
            if (value instanceof java.sql.Clob clob) value = clob.getSubString(1,(int)clob.length());
            if (value instanceof java.sql.Timestamp timestamp) value = timestamp.toLocalDateTime().toString();
            row.put(metadata.getColumnLabel(column),value);
        }
        return row;
    }

    static boolean hasText(String value) { return value != null && !value.isBlank(); }
    static String blankNull(String value) { return hasText(value) ? value.trim() : null; }
    static int integer(String value,int minimum,int maximum,String label) {
        try { int parsed=Integer.parseInt(value); if (parsed<minimum || parsed>maximum) throw new NumberFormatException(); return parsed; }
        catch (NumberFormatException exception) { throw ApiException.badRequest(label + " 범위를 확인해 주세요."); }
    }
    static LocalDate date(String value) {
        if (!hasText(value)) return null;
        try { return LocalDate.parse(value); } catch (java.time.DateTimeException exception) { throw ApiException.badRequest("날짜는 YYYY-MM-DD 형식으로 입력해 주세요."); }
    }
    private static void validateDate(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now(ZoneId.of("Asia/Seoul")))) throw ApiException.badRequest("미래 날짜는 입력할 수 없습니다.");
    }
    private static void addFilter(StringBuilder where,List<Object> args,Map<String,String> params,String key,String column) {
        String value=params.get(key); if (hasText(value)) { if (value.length()>60) throw ApiException.badRequest("검색 조건이 너무 깁니다."); where.append(" AND ").append(column).append("=?");args.add(value); }
    }
}
