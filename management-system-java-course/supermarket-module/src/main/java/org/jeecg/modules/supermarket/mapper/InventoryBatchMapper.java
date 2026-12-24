package org.jeecg.modules.supermarket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.InventoryBatch;
import java.util.List;
import org.jeecg.modules.supermarket.dto.InventoryBatchView;

public interface InventoryBatchMapper extends BaseMapper<InventoryBatch> {
    @Select("select * from sm_inventory_batch where tenant_id=#{tenantId} and product_id=#{productId} and batch_no=#{batchNo} and del_flag=0 for update")
    InventoryBatch selectForUpdate(@Param("tenantId") Integer tenantId, @Param("productId") String productId, @Param("batchNo") String batchNo);
    @Select("select coalesce(sum(available_quantity),0) from sm_inventory_batch where tenant_id=#{tenantId} and product_id=#{productId} and del_flag=0")
    java.math.BigDecimal sumAvailable(@Param("tenantId") Integer tenantId, @Param("productId") String productId);
    // The tenant and illegal-SQL interceptors re-serialize this locking query as
    // "FOR UPDATE ORDER BY", which is invalid in MySQL. Tenant isolation is
    // already explicit in the predicate, so execute the correctly ordered SQL unchanged.
    @InterceptorIgnore(tenantLine = "true", illegalSql = "true")
    @Select("select * from sm_inventory_batch where tenant_id=#{tenantId} and product_id=#{productId} and available_quantity>0 and del_flag=0 order by case when expiry_date is null then 1 else 0 end, expiry_date asc, create_time asc, id asc for update")
    List<InventoryBatch> selectFefoForUpdate(@Param("tenantId") Integer tenantId, @Param("productId") String productId);
    @Select("select * from sm_inventory_batch where id=#{id} and del_flag=0 for update")
    InventoryBatch selectByIdForUpdate(@Param("id") String id);
    @Select("""
        <script>
        select b.id,b.product_id,p.product_name,p.barcode,b.batch_no,b.production_date,b.expiry_date,
               b.unit_cost,b.available_quantity,round(b.available_quantity*b.unit_cost,2) inventory_amount,
               datediff(b.expiry_date,current_date) days_to_expiry,
               case when b.expiry_date is not null and b.expiry_date&lt;current_date then 'EXPIRED'
                    when b.expiry_date is not null and b.expiry_date&lt;=date_add(current_date,interval #{expiryDays} day) then 'EXPIRING'
                    else 'NORMAL' end warning_type
          from sm_inventory_batch b
          join sm_product p on p.id=b.product_id and p.del_flag=0
         where b.del_flag=0
        <if test="productId != null and productId != ''">and b.product_id=#{productId}</if>
        <if test="keyword != null and keyword != ''">
          and (p.product_name like concat('%',#{keyword},'%') or p.barcode like concat('%',#{keyword},'%') or b.batch_no like concat('%',#{keyword},'%'))
        </if>
        <if test="warningType == 'EXPIRING'">and b.available_quantity&gt;0 and b.expiry_date between current_date and date_add(current_date,interval #{expiryDays} day)</if>
        <if test="warningType == 'EXPIRED'">and b.available_quantity&gt;0 and b.expiry_date&lt;current_date</if>
         order by case when b.expiry_date is null then 1 else 0 end,b.expiry_date,b.batch_no
        </script>
        """)
    List<InventoryBatchView> selectBatchViews(@Param("productId") String productId,@Param("keyword") String keyword,@Param("warningType") String warningType,@Param("expiryDays") int expiryDays);
}
