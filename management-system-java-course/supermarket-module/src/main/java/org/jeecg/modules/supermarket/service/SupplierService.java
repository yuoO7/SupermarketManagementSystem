package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.entity.Supplier;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.modules.supermarket.dto.SupplierPaymentRequest;
import org.jeecg.modules.supermarket.entity.SupplierPayable;
import org.jeecg.modules.supermarket.entity.SupplierPayment;
import java.time.LocalDate;
public interface SupplierService extends IService<Supplier> {
 void saveChecked(Supplier value); void updateChecked(Supplier value);
 void deleteSafely(String id);
 IPage<SupplierPayable> payables(Page<SupplierPayable> page,String supplierId,String status,LocalDate startDate,LocalDate endDate);
 IPage<SupplierPayment> payments(Page<SupplierPayment> page,String supplierId,String payableId);
 String registerPayment(SupplierPaymentRequest request,String operator);
 void voidPayment(String id,String reason,String operator);
}
