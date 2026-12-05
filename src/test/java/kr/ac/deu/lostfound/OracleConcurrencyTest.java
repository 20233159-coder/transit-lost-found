package kr.ac.deu.lostfound;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class OracleConcurrencyTest {
 @Autowired JdbcTemplate jdbc;
 @Autowired PlatformTransactionManager manager;
 @Test void simultaneousReturnsHaveExactlyOneWinnerAndNoDuplicate()throws Exception{
  String schema=jdbc.queryForObject("SELECT USER FROM dual",String.class);
  assertThat(schema).startsWith("TLF_TEST_");
  String id="FTEST_CONCURRENT",report="RTEST_CONCURRENT";
  jdbc.update("INSERT INTO found_item(item_id,member_id,storage_id,category_id,title,description,found_date,updated_by) VALUES(?,'user01','L001','C003','동시성검증','자동 테스트 전용',TRUNC(SYSDATE)-1,'admin')",id);
  jdbc.update("INSERT INTO lost_report(report_id,member_id,category_id,title,description,lost_date) VALUES(?,'user01','C003','동시성검증','자동 테스트 전용',TRUNC(SYSDATE)-2)",report);
  ExecutorService workers=Executors.newFixedThreadPool(2);CountDownLatch ready=new CountDownLatch(2),start=new CountDownLatch(1);
  try{
   Callable<Boolean> attempt=()->{ready.countDown();start.await();try{
    new TransactionTemplate(manager).execute(status->jdbc.execute((ConnectionCallback<Void>)c->{try(var call=c.prepareCall("{call SP_RETURN_ITEM(?,?,?)}")){call.setString(1,id);call.setString(2,report);call.setString(3,"admin");call.execute();}return null;}));return true;
   }catch(org.springframework.dao.DataAccessException conflict){return false;}};
   Future<Boolean> a=workers.submit(attempt),b=workers.submit(attempt);
   assertThat(ready.await(5,TimeUnit.SECONDS)).isTrue();start.countDown();
   assertThat(java.util.List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS))).containsExactlyInAnyOrder(true,false);
   assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM return_record WHERE item_id=?",Integer.class,id)).isEqualTo(1);
   assertThat(jdbc.queryForObject("SELECT status FROM lost_report WHERE report_id=?",String.class,report)).isEqualTo("매칭완료");
   assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM storage_location s WHERE stored_count<>(SELECT COUNT(*) FROM found_item f WHERE f.storage_id=s.storage_id AND f.status='보관중')",Integer.class)).isZero();
  }finally{
   start.countDown();workers.shutdownNow();workers.awaitTermination(10,TimeUnit.SECONDS);
   jdbc.update("DELETE FROM return_record WHERE item_id=?",id);
   jdbc.update("DELETE FROM found_item WHERE item_id=?",id);
   jdbc.update("DELETE FROM lost_report WHERE report_id=?",report);
   jdbc.update("DELETE FROM item_audit WHERE item_id=?",id);
  }
 }
}
