package org.jeecg.modules.supermarket.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.SupplierPaymentRequest;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.ReferenceGuard;
import org.jeecg.modules.supermarket.service.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Set;
@Service
public class SupplierServiceImpl extends ServiceImpl<SupplierMapper, Supplier> implements SupplierService {
    private final ReferenceGuard guard;
    private final SupplierPayableMapper payableMapper;
    private final SupplierPaymentMapper paymentMapper;

    public SupplierServiceImpl(
            ReferenceGuard guard, SupplierPayableMapper payableMapper, SupplierPaymentMapper paymentMapper) {
        this.guard = guard;
        this.payableMapper = payableMapper;
        this.paymentMapper = paymentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveChecked(Supplier value) {
        value.setSupplierCode(nextSupplierCode());
        save(value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateChecked(Supplier value) {
        Supplier current = getById(value.getId());
        if (current == null)
            throw new JeecgBootException("供应商不存在或已删除");
        value.setSupplierCode(current.getSupplierCode());
        if (!updateById(value))
            throw new JeecgBootException("供应商不存在或已删除");
    }

    @Override
    public void deleteSafely(String id) {
        if (guard.supplierUsed(id))
            throw new JeecgBootException("供应商已被业务单据使用，请停用，不能删除");
        if (!removeById(id))
            throw new JeecgBootException("供应商不存在或已删除");
    }

    @Override
    public IPage<SupplierPayable> payables(Page<SupplierPayable> page,
            String supplierId,
            String status,
            LocalDate startDate,
            LocalDate endDate) {
        return payableMapper.selectPage(page,
                new LambdaQueryWrapper<SupplierPayable>()
                        .eq(StringUtils.hasText(supplierId), SupplierPayable::getSupplierId, supplierId)
                        .eq(StringUtils.hasText(status), SupplierPayable::getStatus, status)
                        .ge(startDate != null, SupplierPayable::getPayableDate, startDate)
                        .le(endDate != null, SupplierPayable::getPayableDate, endDate)
                        .orderByDesc(SupplierPayable::getPayableDate)
                        .orderByDesc(SupplierPayable::getCreateTime));
    }

    @Override
    public IPage<SupplierPayment> payments(Page<SupplierPayment> page, String supplierId, String payableId) {
        return paymentMapper.selectPage(page,
                new LambdaQueryWrapper<SupplierPayment>()
                        .eq(StringUtils.hasText(supplierId), SupplierPayment::getSupplierId, supplierId)
                        .eq(StringUtils.hasText(payableId), SupplierPayment::getPayableId, payableId)
                        .orderByDesc(SupplierPayment::getPaymentDate));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String registerPayment(SupplierPaymentRequest request, String operator) {
        if (request == null || !StringUtils.hasText(request.getPayableId()))
            throw new JeecgBootException("应付账款不能为空");
        if (request.getPaymentAmount() == null || request.getPaymentAmount().signum() <= 0)
            throw new JeecgBootException("付款金额必须大于0");
        if (!Set.of("CASH", "BANK", "WECHAT", "ALIPAY").contains(request.getPaymentMethod()))
            throw new JeecgBootException("付款方式不正确");
        SupplierPayable payable = payableMapper.selectForUpdate(request.getPayableId());
        if (payable == null)
            throw new JeecgBootException("应付账款不存在");
        if ("VOIDED".equals(payable.getStatus()) || "PAID".equals(payable.getStatus()))
            throw new JeecgBootException("该应付账款不能继续付款");
        if (request.getPaymentAmount().compareTo(payable.getOutstandingAmount()) > 0)
            throw new JeecgBootException("付款金额不能超过未付金额");
        SupplierPayment payment = new SupplierPayment();
        payment.setId(IdWorker.getIdStr());
        payment.setPaymentNo(number("PY"));
        payment.setSupplierId(payable.getSupplierId());
        payment.setPayableId(payable.getId());
        payment.setPaymentDate(request.getPaymentDate() == null ? new Date() : request.getPaymentDate());
        payment.setPaymentAmount(request.getPaymentAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReferenceNo(request.getReferenceNo());
        payment.setStatus("COMPLETED");
        payment.setOperator(operator);
        payment.setRemark(request.getRemark());
        payment.setTenantId(payable.getTenantId());
        paymentMapper.insert(payment);
        applyPaid(payable, payable.getPaidAmount().add(request.getPaymentAmount()));
        return payment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidPayment(String id, String reason, String operator) {
        if (!StringUtils.hasText(reason))
            throw new JeecgBootException("付款作废必须填写原因");
        SupplierPayment snapshot = paymentMapper.selectById(id);
        if (snapshot == null)
            throw new JeecgBootException("付款记录不存在");
        SupplierPayable payable = payableMapper.selectForUpdate(snapshot.getPayableId());
        if (payable == null)
            throw new JeecgBootException("关联应付账款不存在");
        SupplierPayment payment = paymentMapper.selectForUpdate(id);
        if (payment == null || !"COMPLETED".equals(payment.getStatus()))
            throw new JeecgBootException("只有已完成付款可以作废");
        payment.setStatus("VOIDED");
        payment.setRemark((StringUtils.hasText(payment.getRemark()) ? payment.getRemark() + "；" : "")
                + "作废：" + reason + "（" + operator + "）");
        paymentMapper.updateById(payment);
        applyPaid(payable, payable.getPaidAmount().subtract(payment.getPaymentAmount()).max(BigDecimal.ZERO));
    }

    private void applyPaid(SupplierPayable payable, BigDecimal paid) {
        payable.setPaidAmount(paid);
        payable.setOutstandingAmount(payable.getPayableAmount().subtract(paid));
        payable.setStatus(paid.signum() == 0                           ? "UNPAID"
                        : payable.getOutstandingAmount().signum() == 0 ? "PAID"
                                                                       : "PARTIAL");
        payableMapper.updateById(payable);
    }

    private String number(String prefix) {
        return prefix + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + IdWorker.getIdStr().substring(10);
    }

    private String nextSupplierCode() {
        String max = baseMapper.maxSupplierCode();
        int next = 1;
        if (max != null && max.matches("SUP\\d+")) {
            try {
                next = Integer.parseInt(max.substring(3)) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return String.format("SUP%03d", next);
    }
}
