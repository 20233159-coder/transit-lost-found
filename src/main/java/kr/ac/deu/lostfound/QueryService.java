package kr.ac.deu.lostfound;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class QueryService {
    private final JdbcTemplate jdbc;
    public QueryService(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    public Map<String,Object> run(int number, Map<String,String> params) {
        String title;
        String sql;
        Object[] args;
        switch(number) {
            case 1 -> {
                title="특정 노선·기간별 보관 물품";
                var from=TransitService.date(params.getOrDefault("from","2026-05-01"));
                var to=TransitService.date(params.getOrDefault("to","2026-05-31"));
                if (from==null || to==null || from.isAfter(to)) throw ApiException.badRequest("조회 기간을 확인해 주세요.");
                sql="""
                    SELECT f.item_id "itemId",c.major_name "major",c.minor_name "minor",f.description "description",
                           TO_CHAR(f.found_date,'YYYY-MM-DD') "foundDate",s.name "storageName"
                      FROM FOUND_ITEM f JOIN TRANSIT_ROUTE r ON r.route_id=f.route_id
                      JOIN ITEM_CATEGORY c ON c.category_id=f.category_id JOIN STORAGE_LOCATION s ON s.storage_id=f.storage_id
                     WHERE r.route_id=? AND f.found_date>=? AND f.found_date<? AND f.status='보관중'
                     ORDER BY f.found_date DESC,f.item_id
                    """;
                args=new Object[]{params.getOrDefault("routeId","B110"),java.sql.Date.valueOf(from),java.sql.Date.valueOf(to.plusDays(1))};
            }
            case 2 -> {
                title="보관소별 보관 재고 통계";
                sql="""
                    SELECT s.storage_id "storageId",s.name "storageName",COUNT(f.item_id) "storedCount"
                      FROM STORAGE_LOCATION s JOIN FOUND_ITEM f ON f.storage_id=s.storage_id
                     WHERE f.status='보관중' GROUP BY s.storage_id,s.name HAVING COUNT(f.item_id)>=?
                     ORDER BY COUNT(f.item_id) DESC,s.storage_id
                    """;
                args=new Object[]{TransitService.integer(params.getOrDefault("minimum","2"),0,1000000,"최소 재고")};
            }
            case 3 -> {
                title="180일 이상 장기 미수령 물품";
                sql="""
                    SELECT item_id "itemId",title "title",TO_CHAR(found_date,'YYYY-MM-DD') "foundDate",description "description",
                           TRUNC(SYSDATE)-TRUNC(found_date) "daysStored" FROM FOUND_ITEM
                     WHERE status='보관중' AND found_date<=TRUNC(SYSDATE)-180 ORDER BY found_date,item_id
                    """;
                args=new Object[]{};
            }
            case 4 -> {
                title="카테고리·보관소 주소 복합 검색";
                sql="""
                    SELECT f.item_id "itemId",c.major_name "major",c.minor_name "minor",f.description "description",
                           TO_CHAR(f.found_date,'YYYY-MM-DD') "foundDate",s.name "storageName",s.address "address"
                      FROM FOUND_ITEM f JOIN ITEM_CATEGORY c ON c.category_id=f.category_id
                      JOIN STORAGE_LOCATION s ON s.storage_id=f.storage_id
                     WHERE c.major_name=? AND s.address LIKE ? ESCAPE '\\' AND f.status='보관중' ORDER BY f.item_id
                    """;
                String address=params.getOrDefault("address","부산진구");
                if (address.length()>100) throw ApiException.badRequest("주소 검색어가 너무 깁니다.");
                args=new Object[]{params.getOrDefault("major","전자기기"),"%"+address.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%"};
            }
            case 5 -> {
                title="회원별 분실·습득 이력 (스칼라 서브쿼리)";
                sql="""
                    SELECT m.member_id "memberId",m.name "name",
                           (SELECT COUNT(*) FROM LOST_REPORT l WHERE l.member_id=m.member_id) "lostCount",
                           (SELECT COUNT(*) FROM FOUND_ITEM f WHERE f.member_id=m.member_id) "foundCount"
                      FROM MEMBER_ACCOUNT m WHERE m.member_id=?
                    """;
                args=new Object[]{params.getOrDefault("memberId","user01")};
            }
            case 6 -> {
                title="노쇼 주의 이상 회원의 신고 이력";
                sql="""
                    SELECT l.report_id "reportId",m.member_id "memberId",m.name "name",m.member_grade "grade",
                           m.no_show_count "noShowCount",l.description "description",TO_CHAR(l.lost_date,'YYYY-MM-DD') "lostDate"
                      FROM LOST_REPORT l JOIN MEMBER_ACCOUNT m ON m.member_id=l.member_id
                     WHERE m.no_show_count>=1 ORDER BY m.no_show_count DESC,l.report_id
                    """;
                args=new Object[]{};
            }
            case 7 -> {
                title="분실 신고·습득물 매칭 후보";
                sql="""
                    SELECT l.report_id "reportId",f.item_id "itemId",c.major_name "major",c.minor_name "minor",
                           l.description "reportDescription",f.description "itemDescription",
                           TO_CHAR(l.lost_date,'YYYY-MM-DD') "lostDate",TO_CHAR(f.found_date,'YYYY-MM-DD') "foundDate"
                      FROM LOST_REPORT l JOIN FOUND_ITEM f ON f.category_id=l.category_id
                      JOIN ITEM_CATEGORY c ON c.category_id=l.category_id
                     WHERE l.status='찾는중' AND f.status='보관중' AND l.lost_date<=f.found_date ORDER BY l.report_id,f.item_id
                    """;
                args=new Object[]{};
            }
            case 8 -> {
                title="교통수단별 습득 발생 빈도";
                sql="""
                    SELECT r.transport_mode "mode",COUNT(f.item_id) "count" FROM TRANSIT_ROUTE r
                      JOIN FOUND_ITEM f ON f.route_id=r.route_id GROUP BY r.transport_mode
                     ORDER BY COUNT(f.item_id) DESC,r.transport_mode
                    """;
                args=new Object[]{};
            }
            case 9 -> {
                title="물품의 보관소 이관 이력 (자기/별칭 조인)";
                sql="""
                    SELECT h.item_id "itemId",h.transfer_seq "sequence",TO_CHAR(h.transferred_at,'YYYY-MM-DD"T"HH24:MI:SS') "transferredAt",
                           s1.name "fromStorage",s2.name "toStorage",h.reason "reason"
                      FROM TRANSFER_HISTORY h JOIN STORAGE_LOCATION s1 ON s1.storage_id=h.from_storage_id
                      JOIN STORAGE_LOCATION s2 ON s2.storage_id=h.to_storage_id
                     WHERE h.item_id=? ORDER BY h.transfer_seq
                    """;
                args=new Object[]{params.getOrDefault("itemId","F1003")};
            }
            default -> throw ApiException.notFound();
        }
        return execute(title,sql,args);
    }

    private Map<String,Object> execute(String title,String sql,Object[] args) {
        return jdbc.query(connection -> {
            PreparedStatement statement=connection.prepareStatement(sql);
            for (int i=0;i<args.length;i++) statement.setObject(i+1,args[i]);
            return statement;
        },result -> {
            List<String> columns=new ArrayList<>();
            var metadata=result.getMetaData();
            for (int column=1;column<=metadata.getColumnCount();column++) columns.add(metadata.getColumnLabel(column));
            List<Map<String,Object>> rows=new ArrayList<>();
            while(result.next()) rows.add(TransitService.mapRow(result));
            return Map.of("title",title,"sql",sql.strip(),"columns",columns,"rows",rows);
        });
    }
}
