package kr.ac.deu.lostfound;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.sql.CallableStatement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Every test uses the dedicated, real Oracle schema; transactional tests roll back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OracleIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired JdbcTemplate jdbc;
 @Autowired ObjectMapper json;
 int count(String sql,Object... args){return jdbc.queryForObject(sql,Integer.class,args);}
 String body(Object obj)throws Exception{return json.writeValueAsString(obj);}
 Map<String,Object> item(){return Map.of("title","검증용 지갑","description","통합 테스트가 생성한 가상 물품","color","검정","categoryId","C003","routeId","B110","storageId","L001","foundDate",LocalDate.now().minusDays(1).toString());}
 String createItem()throws Exception{
  String out=mvc.perform(post("/api/items").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(item())))
   .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
  return json.readTree(out).get("id").asText();
 }
 void inventories(){assertThat(count("SELECT COUNT(*) FROM storage_location s WHERE stored_count<>(SELECT COUNT(*) FROM found_item f WHERE f.storage_id=s.storage_id AND f.status='보관중')")).isZero();}

 @Test void onlyRealOracleAndIsolatedTestSchema(){
  String metadata=jdbc.execute((ConnectionCallback<String>)c->c.getMetaData().getDatabaseProductName()+"|"+c.getMetaData().getUserName());
  assertThat(metadata).startsWith("Oracle|").contains("TLF_TEST_");
 }
 @Test void schemaHasForeignKeysAndNoInvalidObjects(){
  assertThat(count("SELECT COUNT(*) FROM user_tables")).isEqualTo(10);
  assertThat(count("SELECT COUNT(*) FROM user_constraints WHERE constraint_type='R'")).isEqualTo(16);
  assertThat(count("SELECT COUNT(*) FROM user_errors WHERE attribute='ERROR'")).isZero();
  assertThat(count("SELECT COUNT(*) FROM user_objects WHERE status='INVALID'")).isZero();
  assertThat(count("SELECT COUNT(*) FROM user_objects WHERE object_type='PROCEDURE'")).isEqualTo(5);
  assertThat(count("SELECT COUNT(*) FROM user_objects WHERE object_type='TRIGGER'")).isEqualTo(5);
 }
 @Test void initialInventoryAndTransferLocationsAgree(){
  inventories();
  assertThat(count("SELECT COUNT(*) FROM transfer_history h JOIN found_item f ON f.item_id=h.item_id WHERE h.transfer_seq=(SELECT MAX(h2.transfer_seq) FROM transfer_history h2 WHERE h2.item_id=h.item_id) AND f.storage_id<>h.to_storage_id")).isZero();
 }
 @Test void dashboardUsesActualOracleRows()throws Exception{
  mvc.perform(get("/api/dashboard")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(24)).andExpect(jsonPath("$.returned").value(4));
 }
 @Test void searchJoinsAndPaginates()throws Exception{
  mvc.perform(get("/api/items").param("routeId","B110").param("from","2026-05-01").param("to","2026-05-31").param("status","보관중"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2));
  mvc.perform(get("/api/items").param("size","3").param("page","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.items",hasSize(3))).andExpect(jsonPath("$.total").value(24));
 }
 @Test void searchTreatsInjectionAndWildcardsAsLiteral()throws Exception{
  for(String q:new String[]{"' OR 1=1 --","%","_"}){
   mvc.perform(get("/api/items").param("q",q)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
  }
 }
 @Test void invalidSearchInputIsRejected()throws Exception{
  mvc.perform(get("/api/items").param("page","-1")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/items").param("size","10000")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/items").param("from","2026-06-01").param("to","2026-05-01")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/items").param("from","not-a-date")).andExpect(status().isBadRequest());
 }
 @Test void anonymousResponsesHideMemberAndAuditData()throws Exception{
  mvc.perform(get("/api/items/F1001")).andExpect(status().isOk())
   .andExpect(jsonPath("$.item.memberId").doesNotExist()).andExpect(jsonPath("$.audit",empty()));
 }
 @Test void protectedReadsAndCsrfAreEnforced()throws Exception{
  mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/reports").with(user("user01").roles("USER")).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isForbidden());
  mvc.perform(get("/api/admin/database").with(user("user01").roles("USER"))).andExpect(status().isForbidden());
 }
 @Test void realLoginAuthenticatesBcryptAndRefreshesSession()throws Exception{
  var initial=mvc.perform(get("/api/session")).andExpect(status().isOk()).andReturn();
  MockHttpSession session=(MockHttpSession)initial.getRequest().getSession(false);
  String token=json.readTree(initial.getResponse().getContentAsString()).get("csrfToken").asText();
  var logged=mvc.perform(post("/api/login").session(session).header("X-CSRF-TOKEN",token)
   .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("username","admin").param("password","Admin2026!"))
   .andExpect(status().isOk()).andReturn();
  mvc.perform(get("/api/session").session((MockHttpSession)logged.getRequest().getSession(false)))
   .andExpect(jsonPath("$.authenticated").value(true)).andExpect(jsonPath("$.role").value("ADMIN"));
 }
 @Test void wrongPasswordRejected()throws Exception{
  mvc.perform(post("/api/login").with(csrf()).param("username","admin").param("password","wrong"))
   .andExpect(status().isUnauthorized());
 }
 @Test void memberReportsAreScopedToOwner()throws Exception{
  JsonNode items=json.readTree(mvc.perform(get("/api/reports").with(user("user01").roles("USER")))
   .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("items");
  assertThat(items.size()).isGreaterThan(0);
  for(JsonNode r:items)assertThat(r.get("memberId").asText()).isEqualTo("user01");
  mvc.perform(post("/api/reports/R1002/cancel").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isForbidden());
 }
 @Test void memberCanCreateAndCancelOwnReport()throws Exception{
  var request=Map.of("title","검증용 신고","description","검정 지갑을 잃어버린 가상 신고","categoryId","C003","routeId","B110","lostDate",LocalDate.now().minusDays(2).toString());
  String out=mvc.perform(post("/api/reports").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(request)))
   .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
  String id=json.readTree(out).get("id").asText();
  assertThat(jdbc.queryForObject("SELECT member_id FROM lost_report WHERE report_id=?",String.class,id)).isEqualTo("user01");
  mvc.perform(post("/api/reports/"+id+"/cancel").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT status FROM lost_report WHERE report_id=?",String.class,id)).isEqualTo("취소");
 }
 @Test void webInsertUpdateDeleteAutomaticallyFiresTriggers()throws Exception{
  int before=count("SELECT stored_count FROM storage_location WHERE storage_id='L001'");
  String id=createItem();
  assertThat(count("SELECT stored_count FROM storage_location WHERE storage_id='L001'")).isEqualTo(before+1);
  var edited=new java.util.HashMap<>(item());edited.put("title","수정한 검증용 지갑");
  mvc.perform(put("/api/items/"+id).with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(edited)))
   .andExpect(status().isOk());
  mvc.perform(delete("/api/items/"+id).with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk());
  assertThat(count("SELECT stored_count FROM storage_location WHERE storage_id='L001'")).isEqualTo(before);
  assertThat(count("SELECT COUNT(*) FROM item_audit WHERE item_id=? AND operation='INSERT'",id)).isEqualTo(1);
  assertThat(count("SELECT COUNT(*) FROM item_audit WHERE item_id=? AND operation='UPDATE'",id)).isEqualTo(1);
  assertThat(count("SELECT COUNT(*) FROM item_audit WHERE item_id=? AND operation='DELETE' AND actor_id='admin'",id)).isEqualTo(1);
  inventories();
 }
 @Test void transferCallableChangesLocationCountsAndHistoryAtomically()throws Exception{
  String id=createItem();int before=count("SELECT stored_count FROM storage_location WHERE storage_id='L002'");
  mvc.perform(post("/api/items/"+id+"/transfer").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(Map.of("toStorageId","L002","reason","검증 이관"))))
   .andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT storage_id FROM found_item WHERE item_id=?",String.class,id)).isEqualTo("L002");
  assertThat(count("SELECT COUNT(*) FROM transfer_history WHERE item_id=? AND transfer_seq=1 AND from_storage_id='L001' AND to_storage_id='L002'",id)).isEqualTo(1);
  assertThat(count("SELECT stored_count FROM storage_location WHERE storage_id='L002'")).isEqualTo(before+1);inventories();
 }
 @Test void invalidTransferLeavesNoPartialHistory()throws Exception{
  String id=createItem();
  mvc.perform(post("/api/items/"+id+"/transfer").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(Map.of("toStorageId","L001","reason","동일 위치"))))
   .andExpect(status().is4xxClientError());
  assertThat(count("SELECT COUNT(*) FROM transfer_history WHERE item_id=?",id)).isZero();inventories();
 }
 @Test void returnCallableCompletesItemReportAndUniqueRecord()throws Exception{
  mvc.perform(post("/api/items/F1004/return").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(Map.of("reportId","R1003"))))
   .andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT status FROM found_item WHERE item_id='F1004'",String.class)).isEqualTo("반환완료");
  assertThat(jdbc.queryForObject("SELECT status FROM lost_report WHERE report_id='R1003'",String.class)).isEqualTo("매칭완료");
  assertThat(count("SELECT COUNT(*) FROM return_record WHERE item_id='F1004' AND report_id='R1003'")).isEqualTo(1);inventories();
 }
 @Test void incompatibleReturnRollsBackAllEffects()throws Exception{
  mvc.perform(post("/api/items/F1004/return").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(Map.of("reportId","R1002"))))
   .andExpect(status().is4xxClientError());
  assertThat(jdbc.queryForObject("SELECT status FROM found_item WHERE item_id='F1004'",String.class)).isEqualTo("보관중");
  assertThat(count("SELECT COUNT(*) FROM return_record WHERE item_id='F1004'")).isZero();inventories();
 }
 @Test void disposalEnforces180DayRuleAndTriggers()throws Exception{
  mvc.perform(post("/api/items/F1007/dispose").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().is4xxClientError());
  mvc.perform(post("/api/items/F1006/dispose").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT status FROM found_item WHERE item_id='F1006'",String.class)).isEqualTo("폐기");inventories();
 }
 @Test void rebuildCallableReturnsOutParameter()throws Exception{
  mvc.perform(post("/api/admin/rebuild-inventory").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.changed").value(3));inventories();
 }
 @Test void noShowProcedureAndGradeTriggerIncludeWarning()throws Exception{
  mvc.perform(post("/api/admin/members/user02/no-show").with(user("admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT member_grade FROM member_account WHERE member_id='user02'",String.class)).isEqualTo("경고(노쇼2회)");
  mvc.perform(get("/api/admin/queries/6").with(user("admin").roles("ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.rows",not(empty())));
 }
 @ParameterizedTest @ValueSource(ints={1,2,3,4,5,6,7,8,9})
 void allNineQueriesExecuteOnRealOracle(int number)throws Exception{
  mvc.perform(get("/api/admin/queries/"+number).with(user("admin").roles("ADMIN")))
   .andExpect(status().isOk()).andExpect(jsonPath("$.sql",not(emptyOrNullString())))
   .andExpect(jsonPath("$.columns",not(empty()))).andExpect(jsonPath("$.rows",not(empty())));
 }
 @Test void databaseDiagnosticsAreRealAndAdminOnly()throws Exception{
  mvc.perform(get("/api/admin/database").with(user("admin").roles("ADMIN")))
   .andExpect(status().isOk()).andExpect(jsonPath("$.databaseProduct").value("Oracle"))
   .andExpect(jsonPath("$.inventoryConsistent").value(true)).andExpect(jsonPath("$.errors",empty()));
 }
 @Test void validationRejectsMissingReferencesAndFutureDate()throws Exception{
  var future=new java.util.HashMap<>(item());future.put("foundDate",LocalDate.now().plusDays(1).toString());
  mvc.perform(post("/api/items").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(future)))
   .andExpect(status().isBadRequest());
  var bad=new java.util.HashMap<>(item());bad.put("categoryId","DOES_NOT_EXIST");
  mvc.perform(post("/api/items").with(user("user01").roles("USER")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(bad)))
   .andExpect(status().is4xxClientError());
 }
 @Test void unknownObjectsAndCompletedDeletesRejected()throws Exception{
  mvc.perform(get("/api/items/UNKNOWN")).andExpect(status().isNotFound());
  mvc.perform(delete("/api/items/F1002").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().is4xxClientError());
 }
 @Test void tenThousandRowsRemainSearchableAndInventoryConsistent()throws Exception{
  long started=System.nanoTime();
  var rows=java.util.stream.IntStream.range(0,10000).boxed().toList();
  jdbc.batchUpdate("INSERT INTO found_item(item_id,member_id,storage_id,category_id,title,description,found_date,updated_by) VALUES(?,'user01','L001','C003',?,'자동 검증 후 롤백되는 가상 데이터',TRUNC(SYSDATE)-1,'admin')",
   rows,500,(statement,i)->{statement.setString(1,"FLOAD"+i);statement.setString(2,"대용량 검증 물품 "+i);});
  long loaded=System.nanoTime();
  mvc.perform(get("/api/items").param("q","대용량 검증").param("size","60").param("page","100"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(10000)).andExpect(jsonPath("$.items",hasSize(60)));
  inventories();
  java.nio.file.Files.writeString(java.nio.file.Path.of("target/volume-result.json"),
   "{\"rows\":10000,\"insertMs\":"+((loaded-started)/1000000)+",\"searchAndIntegrityMs\":"+((System.nanoTime()-loaded)/1000000)+",\"database\":\"Oracle XE 18c\",\"disposition\":\"transaction rolled back\"}");
 }
}
