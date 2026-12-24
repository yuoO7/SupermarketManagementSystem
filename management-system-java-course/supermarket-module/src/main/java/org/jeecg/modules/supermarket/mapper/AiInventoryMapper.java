package org.jeecg.modules.supermarket.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AiInventoryMapper {
    record Stock(String productName, String barcode, String unit, BigDecimal warningStock,
                 BigDecimal totalQuantity, BigDecimal expiredQuantity, BigDecimal usableQuantity,
                 LocalDate nearestExpiryDate) {}

    record Batch(String productName, String barcode, String unit, String batchNo,
                 LocalDate expiryDate, BigDecimal quantity) {}

    record Demand(String productName, String barcode, String unit, BigDecimal warningStock,
                  BigDecimal usableQuantity, BigDecimal salesQuantity, BigDecimal returnQuantity) {}

    String STOCK = """
            from sm_product p
            left join (
                select product_id, sum(available_quantity) total,
                       sum(case when expiry_date &lt; #{today} then available_quantity else 0 end) expired,
                       min(case when available_quantity &gt; 0 then expiry_date end) nearest
                from sm_inventory_batch where del_flag=0 group by product_id
            ) b on b.product_id=p.id
            """;
    String ACTIVE_PRODUCTS = """
            where p.del_flag=0 and p.status=1
            <if test="keyword != null">
              and (locate(#{keyword},p.product_name)>0 or locate(#{keyword},p.barcode)>0)
            </if>
            """;

    @Select("""
            <script>
            select p.product_name,p.barcode,p.unit,coalesce(p.warning_stock,0) warningStock,
                   coalesce(b.total,0) totalQuantity,coalesce(b.expired,0) expiredQuantity,
                   coalesce(b.total-b.expired,0) usableQuantity,b.nearest nearestExpiryDate
            """ + STOCK + ACTIVE_PRODUCTS + """
            <if test="low">
              and coalesce(b.total,0) &lt;= coalesce(p.warning_stock,0)
            </if>
            order by coalesce(b.total,0)-coalesce(p.warning_stock,0),p.product_name,p.id
            limit #{limit}
            </script>
            """)
    List<Stock> stock(@Param("today") LocalDate today, @Param("keyword") String keyword,
                      @Param("low") boolean low, @Param("limit") int limit);

    @Select("""
            <script>
            select p.product_name,p.barcode,p.unit,b.batch_no,b.expiry_date,b.available_quantity
            from sm_inventory_batch b join sm_product p on p.id=b.product_id
            where b.del_flag=0 and p.del_flag=0 and b.available_quantity>0
            <choose>
              <when test="expired">and b.expiry_date &lt; #{today}</when>
              <otherwise>and b.expiry_date between #{today} and #{until}</otherwise>
            </choose>
            <if test="keyword != null">
              and (locate(#{keyword},p.product_name)>0 or locate(#{keyword},p.barcode)>0)
            </if>
            order by b.expiry_date,p.product_name,b.id limit #{limit}
            </script>
            """)
    List<Batch> batches(@Param("today") LocalDate today, @Param("until") LocalDate until,
                        @Param("keyword") String keyword, @Param("expired") boolean expired,
                        @Param("limit") int limit);

    // Aggregate each source by product before joining so multiple batches never multiply sales.
    @Select("""
            <script>
            select p.product_name,p.barcode,p.unit,coalesce(p.warning_stock,0) warningStock,
                   coalesce(b.total-b.expired,0) usableQuantity,
                   coalesce(s.qty,0) salesQuantity,coalesce(r.qty,0) returnQuantity
            """ + STOCK + """
            left join (
                select i.product_id,sum(i.quantity) qty from sm_sale_out_order_item i
                join sm_sale_out_order o on o.id=i.sale_out_order_id
                where i.del_flag=0 and o.del_flag=0 and o.status='COMPLETED'
                  and o.sale_time>=#{start} and o.sale_time &lt; #{until}
                group by i.product_id
            ) s on s.product_id=p.id
            left join (
                select i.product_id,sum(i.return_quantity) qty from sm_sale_return_order_item i
                join sm_sale_return_order o on o.id=i.sale_return_order_id
                where i.del_flag=0 and o.del_flag=0 and o.status='COMPLETED'
                  and o.return_time>=#{start} and o.return_time &lt; #{until}
                group by i.product_id
            ) r on r.product_id=p.id
            """ + ACTIVE_PRODUCTS + """
            </script>
            """)
    List<Demand> demand(@Param("today") LocalDate today, @Param("start") LocalDate start,
                        @Param("until") LocalDate until, @Param("keyword") String keyword);
}
