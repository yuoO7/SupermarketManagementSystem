<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <PageWrapper title="供应商管理"
    ><a-tabs v-model:active-key="activeTab" @change="onTabChange">
      <a-tab-pane key="master" tab="供应商档案"
        ><MasterDataPage kind="supplier" title="供应商" :columns="columns" :search-fields="search" :form-fields="fields"
      /></a-tab-pane>
      <a-tab-pane key="reconcile" tab="应付与付款"
        ><a-card :bordered="false"
          ><a-space class="mb"
            ><a-select v-model:value="supplierId" allow-clear style="width: 240px" placeholder="全部供应商" :options="suppliers" /><a-select
              v-model:value="payableStatus"
              allow-clear
              style="width: 140px"
              placeholder="全部状态"
              :options="payableStatuses"
            /><a-button type="primary" @click="load">查询</a-button></a-space
          ><a-range-picker
            v-model:value="dateRange"
            value-format="YYYY-MM-DD"
            class="date-filter"
            allow-clear
            :placeholder="['开始日期', '结束日期']"
          />
          <a-statistic class="mb" title="当前筛选未付合计" :value="outstandingTotal" :precision="2" />
          <a-table row-key="id" :columns="payableColumns" :data-source="payables" :pagination="false"
            ><template #bodyCell="{ column, record }"
              ><template v-if="column.key === 'action'"
                ><a-button v-auth="'supermarket:supplier:payment'" type="link" :disabled="record.outstandingAmount <= 0" @click="openPay(record)"
                  >登记付款</a-button
                ></template
              ></template
            ></a-table
          >
          <a-divider>付款记录（含已作废历史）</a-divider
          ><a-table row-key="id" :columns="paymentColumns" :data-source="payments" :pagination="false"
            ><template #bodyCell="{ column, record }"
              ><template v-if="column.key === 'status'"
                ><a-tag :color="record.status === 'COMPLETED' ? 'green' : 'default'">{{
                  record.status === 'COMPLETED' ? '已完成' : '已作废'
                }}</a-tag></template
              ><template v-if="column.key === 'action'"
                ><a-button
                  v-if="record.status === 'COMPLETED'"
                  v-auth="'supermarket:supplier:payment:void'"
                  danger
                  type="link"
                  @click="openVoid(record)"
                  >作废纠错</a-button
                ></template
              ></template
            ></a-table
          >
        </a-card></a-tab-pane
      ></a-tabs
    >
    <a-modal v-model:open="payVisible" title="登记付款" @ok="submitPay"
      ><a-form :model="payment" :label-col="{ span: 6 }"
        ><a-form-item label="未付金额">{{ selected?.outstandingAmount }}</a-form-item
        ><a-form-item label="付款金额" required
          ><a-input-number
            v-model:value="payment.paymentAmount"
            :min="0.01"
            :max="selected?.outstandingAmount"
            :precision="2"
            style="width: 100%" /></a-form-item
        ><a-form-item label="付款方式" required><a-select v-model:value="payment.paymentMethod" :options="methods" /></a-form-item
        ><a-form-item label="凭证号"><a-input v-model:value="payment.referenceNo" /></a-form-item
        ><a-form-item label="备注"><a-textarea v-model:value="payment.remark" /></a-form-item></a-form
    ></a-modal>
    <a-modal v-model:open="voidVisible" title="作废付款记录" @ok="submitVoid"
      ><a-alert message="历史付款金额不会修改；记录将标记为已作废，并恢复对应未付金额。" type="warning" class="mb" /><a-textarea
        v-model:value="voidReason"
        placeholder="必填：作废原因"
    /></a-modal>
  </PageWrapper>
</template>
<script lang="ts" setup>
  import { computed, onMounted, reactive, ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { PageWrapper } from '/@/components/Page';
  import MasterDataPage from '../components/MasterDataPage.vue';
  import {
    listEnabledMasterData,
    listSupplierPayments,
    listSupplierReconcilePayables,
    registerSupplierPayment,
    voidSupplierPayment,
  } from '/@/api/supermarket';
  const activeTab = ref('master'),
    supplierId = ref(),
    dateRange = ref<string[]>(),
    payableStatus = ref(),
    suppliers = ref<any[]>([]),
    payables = ref<any[]>([]),
    payments = ref<any[]>([]),
    payVisible = ref(false),
    voidVisible = ref(false),
    selected = ref<any>(),
    voidTarget = ref<any>(),
    voidReason = ref(''),
    payment = reactive<any>({});
  const status = [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
    columns = [
      { title: '供应商编码', dataIndex: 'supplierCode' },
      { title: '供应商名称', dataIndex: 'supplierName' },
      { title: '联系人', dataIndex: 'contactName' },
      { title: '联系电话', dataIndex: 'contactPhone' },
      { title: '地址', dataIndex: 'address' },
      { title: '账期(天)', dataIndex: 'creditDays' },
    ],
    search = [
      { name: 'supplierName', label: '供应商名称' },
      { name: 'supplierCode', label: '供应商编码' },
    ],
    fields = [
      { name: 'supplierCode', label: '供应商编码', disabled: true, placeholder: '系统自动生成' },
      { name: 'supplierName', label: '供应商名称', required: true },
      { name: 'contactName', label: '联系人' },
      { name: 'contactPhone', label: '联系电话' },
      { name: 'address', label: '地址', span: 24 },
      { name: 'bankName', label: '开户行' },
      { name: 'bankAccount', label: '银行账号' },
      { name: 'creditDays', label: '账期天数', type: 'number', min: 0, precision: 0 },
      { name: 'status', label: '状态', type: 'select', options: status, required: true },
      { name: 'remark', label: '结算备注', type: 'textarea', span: 24 },
    ];
  const payableStatuses = [
      { label: '未付款', value: 'UNPAID' },
      { label: '部分付款', value: 'PARTIAL' },
      { label: '已付清', value: 'PAID' },
    ],
    methods = [
      { label: '现金', value: 'CASH' },
      { label: '银行转账', value: 'BANK' },
      { label: '微信', value: 'WECHAT' },
      { label: '支付宝', value: 'ALIPAY' },
    ],
    payableColumns = [
      { title: '应付单号', dataIndex: 'payableNo' },
      { title: '入库单号', dataIndex: 'stockInNo' },
      { title: '应付日期', dataIndex: 'payableDate' },
      { title: '应付金额', dataIndex: 'payableAmount' },
      { title: '已付金额', dataIndex: 'paidAmount' },
      { title: '未付金额', dataIndex: 'outstandingAmount' },
      { title: '状态', dataIndex: 'status' },
      { title: '操作', key: 'action' },
    ],
    paymentColumns = [
      { title: '付款单号', dataIndex: 'paymentNo' },
      { title: '付款时间', dataIndex: 'paymentDate' },
      { title: '金额', dataIndex: 'paymentAmount' },
      { title: '方式', dataIndex: 'paymentMethod' },
      { title: '经办人', dataIndex: 'operator' },
      { title: '状态', key: 'status', dataIndex: 'status' },
      { title: '备注/作废原因', dataIndex: 'remark' },
      { title: '操作', key: 'action' },
    ];
  const outstandingTotal = computed(() => payables.value.reduce((n, v) => n + Number(v.outstandingAmount || 0), 0));
  async function load() {
    payables.value = (
      await listSupplierReconcilePayables({
        supplierId: supplierId.value,
        status: payableStatus.value,
        startDate: dateRange.value?.[0],
        endDate: dateRange.value?.[1],
        pageNo: 1,
        pageSize: 200,
      })
    ).records;
    payments.value = (await listSupplierPayments({ supplierId: supplierId.value, pageNo: 1, pageSize: 200 })).records;
  }
  function onTabChange(key: string) {
    if (key === 'reconcile') load();
  }
  function openPay(v: any) {
    selected.value = v;
    Object.assign(payment, { payableId: v.id, paymentAmount: v.outstandingAmount, paymentMethod: 'BANK', referenceNo: '', remark: '' });
    payVisible.value = true;
  }
  async function submitPay() {
    await registerSupplierPayment({ ...payment });
    message.success('付款登记成功');
    payVisible.value = false;
    load();
  }
  function openVoid(v: any) {
    voidTarget.value = v;
    voidReason.value = '';
    voidVisible.value = true;
  }
  async function submitVoid() {
    if (!voidReason.value.trim()) {
      message.warning('请填写作废原因');
      return;
    }
    await voidSupplierPayment(voidTarget.value.id, voidReason.value);
    message.success('付款已作废，未付金额已恢复');
    voidVisible.value = false;
    load();
  }
  onMounted(async () => {
    const data: any[] = await listEnabledMasterData('supplier');
    suppliers.value = data.map((v) => ({ label: v.supplierName, value: v.id }));
  });
</script>
<style scoped>
  .mb {
    margin-bottom: 16px;
  }
  .date-filter {
    width: 260px;
    margin: 0 0 16px 8px;
  }
</style>
