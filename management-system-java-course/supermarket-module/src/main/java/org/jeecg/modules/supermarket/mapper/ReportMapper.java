package org.jeecg.modules.supermarket.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.dto.*;
import java.time.LocalDate;
import java.util.List;

public interface ReportMapper {
    @Select("""
      <script>
      select d.report_date reportDate,coalesce(s.sales_amount,0) salesAmount,coalesce(r.return_amount,0) returnAmount,
             coalesce(s.sales_amount,0)-coalesce(r.return_amount,0) netSalesAmount,coalesce(s.document_count,0) documentCount,
             case when coalesce(s.document_count,0)=0 then 0 else round(s.sales_amount/s.document_count,2) end averageDocumentAmount
      from (select date(sale_time) report_date from sm_sale_out_order where status='COMPLETED' and del_flag=0
            union select date(return_time) from sm_sale_return_order where status='COMPLETED' and del_flag=0) d
      left join (select date(sale_time) report_date,sum(total_amount) sales_amount,count(*) document_count from sm_sale_out_order
                 where status='COMPLETED' and del_flag=0 group by date(sale_time)) s on s.report_date=d.report_date
      left join (select date(return_time) report_date,sum(refund_amount) return_amount from sm_sale_return_order
                 where status='COMPLETED' and del_flag=0 group by date(return_time)) r on r.report_date=d.report_date
      where d.report_date between #{startDate} and #{endDate} order by d.report_date desc
      </script>
      """)
    List<DailySalesReport> daily(@Param("startDate") LocalDate startDate,@Param("endDate") LocalDate endDate);

    @Select("""
      select p.id productId,p.barcode,p.product_name productName,coalesce(s.qty,0) salesQuantity,coalesce(s.amount,0) salesAmount,
             coalesce(r.qty,0) returnQuantity,coalesce(r.amount,0) returnAmount,coalesce(s.qty,0)-coalesce(r.qty,0) netQuantity,
             coalesce(s.amount,0)-coalesce(r.amount,0) netSalesAmount,coalesce(b.stock,0) stockQuantity,s.last_sale lastSaleTime
      from sm_product p
      left join (select i.product_id,sum(i.quantity) qty,sum(i.amount) amount,max(o.sale_time) last_sale from sm_sale_out_order_item i
                 join sm_sale_out_order o on o.id=i.sale_out_order_id and o.status='COMPLETED' and o.del_flag=0
                 where i.del_flag=0 and date(o.sale_time) between #{startDate} and #{endDate} group by i.product_id) s on s.product_id=p.id
      left join (select i.product_id,sum(i.return_quantity) qty,sum(i.refund_amount) amount from sm_sale_return_order_item i
                 join sm_sale_return_order o on o.id=i.sale_return_order_id and o.status='COMPLETED' and o.del_flag=0
                 where i.del_flag=0 and date(o.return_time) between #{startDate} and #{endDate} group by i.product_id) r on r.product_id=p.id
      left join (select product_id,sum(available_quantity) stock from sm_inventory_batch where del_flag=0 group by product_id) b on b.product_id=p.id
      where p.del_flag=0 and (coalesce(s.qty,0)>0 or coalesce(r.qty,0)>0)
      order by case when #{sortBy}='AMOUNT' then coalesce(s.amount,0)-coalesce(r.amount,0) else coalesce(s.qty,0)-coalesce(r.qty,0) end desc,p.product_name
      limit #{limit}
      """)
    List<ProductSalesReport> bestSelling(@Param("startDate") LocalDate startDate,@Param("endDate") LocalDate endDate,@Param("sortBy") String sortBy,@Param("limit") int limit);

    @Select("""
      select p.id productId,p.barcode,p.product_name productName,0 salesQuantity,0 salesAmount,0 returnQuantity,0 returnAmount,
             0 netQuantity,0 netSalesAmount,b.stock stockQuantity,max(o.sale_time) lastSaleTime
      from sm_product p join (select product_id,sum(available_quantity) stock from sm_inventory_batch where del_flag=0 group by product_id having sum(available_quantity)>0) b on b.product_id=p.id
      left join sm_sale_out_order_item i on i.product_id=p.id and i.del_flag=0
      left join sm_sale_out_order o on o.id=i.sale_out_order_id and o.status='COMPLETED' and o.del_flag=0
      where p.del_flag=0 group by p.id,p.barcode,p.product_name,b.stock
      having max(o.sale_time) is null or max(o.sale_time)<date_sub(current_date,interval #{days} day)
      order by lastSaleTime,p.product_name
      """)
    List<ProductSalesReport> slowMoving(@Param("days") int days);

    @Select("""
      select p.id productId,p.barcode,p.product_name productName,
             coalesce(s.revenue,0)-coalesce(r.revenue,0) netRevenue,coalesce(s.cost,0)-coalesce(r.cost,0) netCost,
             (coalesce(s.revenue,0)-coalesce(r.revenue,0))-(coalesce(s.cost,0)-coalesce(r.cost,0)) grossProfit,
             case when coalesce(s.revenue,0)-coalesce(r.revenue,0)=0 then 0 else round(((coalesce(s.revenue,0)-coalesce(r.revenue,0))-(coalesce(s.cost,0)-coalesce(r.cost,0)))*100/(coalesce(s.revenue,0)-coalesce(r.revenue,0)),2) end grossMarginRate
      from sm_product p
      left join (select i.product_id,sum(i.amount) revenue,sum(i.cost_amount) cost from sm_sale_out_order_item i join sm_sale_out_order o on o.id=i.sale_out_order_id and o.status='COMPLETED' and o.del_flag=0 where i.del_flag=0 and date(o.sale_time) between #{startDate} and #{endDate} group by i.product_id) s on s.product_id=p.id
      left join (select i.product_id,sum(i.refund_amount) revenue,sum(i.return_quantity*i.unit_cost) cost from sm_sale_return_order_item i join sm_sale_return_order o on o.id=i.sale_return_order_id and o.status='COMPLETED' and o.del_flag=0 where i.del_flag=0 and date(o.return_time) between #{startDate} and #{endDate} group by i.product_id) r on r.product_id=p.id
      where p.del_flag=0 and (coalesce(s.revenue,0)<>0 or coalesce(r.revenue,0)<>0) order by grossProfit desc,p.product_name
      """)
    List<GrossProfitReport> grossProfit(@Param("startDate") LocalDate startDate,@Param("endDate") LocalDate endDate);

    @Select("""
      <script>select l.id,l.occurred_time occurredTime,p.barcode,p.product_name productName,l.batch_no batchNo,l.business_type businessType,
      l.business_no businessNo,l.quantity_change quantityChange,l.balance_quantity balanceQuantity,l.unit_cost unitCost,l.amount_change amountChange,l.operator,l.remark
      from sm_inventory_ledger l join sm_product p on p.id=l.product_id and p.del_flag=0 where l.del_flag=0
      <if test="productId != null and productId != ''">and l.product_id=#{productId}</if>
      <if test="businessType != null and businessType != ''">and l.business_type=#{businessType}</if>
      <if test="startDate != null">and date(l.occurred_time)&gt;=#{startDate}</if><if test="endDate != null">and date(l.occurred_time)&lt;=#{endDate}</if>
      order by l.occurred_time desc,l.id desc</script>
      """)
    IPage<InventoryLedgerReport> ledger(Page<InventoryLedgerReport> page,@Param("productId") String productId,@Param("businessType") String businessType,@Param("startDate") LocalDate startDate,@Param("endDate") LocalDate endDate);
}
