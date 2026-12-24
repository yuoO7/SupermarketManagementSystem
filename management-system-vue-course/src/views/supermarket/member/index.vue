<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <PageWrapper title="会员管理">
    <a-tabs v-model:active-key="tab">
      <a-tab-pane key="master" tab="会员档案"
        ><MasterDataPage kind="member" title="会员" :columns="columns" :search-fields="search" :form-fields="fields"
      /></a-tab-pane>
      <a-tab-pane key="records" tab="消费与账户记录"
        ><a-card :bordered="false">
          <a-space class="mb"
            ><a-select
              v-model:value="memberId"
              show-search
              option-filter-prop="label"
              style="width: 280px"
              placeholder="选择会员"
              :options="members"
              @change="loadRecords"
            /><a-button v-auth="'supermarket:member:adjust'" type="primary" :disabled="!memberId" @click="openAdjust">人工调整</a-button></a-space
          >
          <a-row :gutter="16" class="mb"
            ><a-col :span="6"><a-statistic title="消费单数" :value="summary.orderCount || 0" /></a-col
            ><a-col :span="6"><a-statistic title="消费金额" :value="summary.grossConsumption || 0" :precision="2" /></a-col
            ><a-col :span="6"><a-statistic title="退回金额" :value="summary.returnAmount || 0" :precision="2" /></a-col
            ><a-col :span="6"><a-statistic title="净消费" :value="summary.netConsumption || 0" :precision="2" /></a-col
          ></a-row>
          <a-tabs
            ><a-tab-pane key="sale" tab="销售出库"
              ><a-table row-key="id" :columns="saleColumns" :data-source="sales" :pagination="false" /></a-tab-pane
            ><a-tab-pane key="balance" tab="余额流水"
              ><a-table row-key="id" :columns="balanceColumns" :data-source="flows.balanceFlows || []" :pagination="false" /></a-tab-pane
            ><a-tab-pane key="points" tab="积分流水"
              ><a-table row-key="id" :columns="pointsColumns" :data-source="flows.pointsFlows || []" :pagination="false" /></a-tab-pane
          ></a-tabs> </a-card
      ></a-tab-pane>
    </a-tabs>
    <a-modal v-model:open="adjustVisible" title="会员余额/积分人工调整" @ok="submitAdjust"
      ><a-alert message="调整只写入人工流水，不参与销售结算；负数表示扣减。" type="info" show-icon class="mb" /><a-form
        :model="adjust"
        :label-col="{ span: 6 }"
        ><a-form-item label="余额变化"><a-input-number v-model:value="adjust.balanceChange" :precision="2" style="width: 100%" /></a-form-item
        ><a-form-item label="积分变化"><a-input-number v-model:value="adjust.pointsChange" :precision="0" style="width: 100%" /></a-form-item
        ><a-form-item label="调整原因" required><a-textarea v-model:value="adjust.reason" /></a-form-item></a-form
    ></a-modal>
  </PageWrapper>
</template>
<script lang="ts" setup>
  import { onMounted, reactive, ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { PageWrapper } from '/@/components/Page';
  import MasterDataPage from '../components/MasterDataPage.vue';
  import { adjustMember, getMemberConsumptionSummary, getMemberFlows, listEnabledMasterData, listMemberConsumption } from '/@/api/supermarket';
  const tab = ref('master'),
    memberId = ref(),
    members = ref<any[]>([]),
    sales = ref<any[]>([]),
    flows = ref<any>({}),
    summary = ref<any>({}),
    adjustVisible = ref(false),
    adjust = reactive<any>({ balanceChange: 0, pointsChange: 0, reason: '' });
  const status = [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
    gender = [
      { label: '未知', value: 0 },
      { label: '男', value: 1 },
      { label: '女', value: 2 },
    ];
  const columns = [
      { title: '会员编号', dataIndex: 'memberNo' },
      { title: '姓名', dataIndex: 'memberName' },
      { title: '手机号', dataIndex: 'mobile' },
      { title: '余额', dataIndex: 'balance' },
      { title: '积分', dataIndex: 'points' },
      { title: '累计消费', dataIndex: 'totalConsumption' },
    ],
    search = [
      { name: 'memberName', label: '会员姓名' },
      { name: 'mobile', label: '手机号' },
    ];
  const fields = [
    { name: 'memberNo', label: '会员编号', disabled: true, placeholder: '系统自动生成' },
    { name: 'memberName', label: '会员姓名', required: true },
    { name: 'mobile', label: '手机号', required: true, maxlength: 11 },
    { name: 'gender', label: '性别', type: 'select', options: gender },
    { name: 'birthday', label: '生日', type: 'date' },
    { name: 'status', label: '状态', type: 'select', options: status, required: true },
    { name: 'remark', label: '备注', type: 'textarea', span: 24 },
  ];
  const saleColumns = [
      { title: '出库单号', dataIndex: 'orderNo' },
      { title: '销售时间', dataIndex: 'saleTime' },
      { title: '数量', dataIndex: 'totalQuantity' },
      { title: '金额', dataIndex: 'totalAmount' },
      { title: '审核人', dataIndex: 'completedBy' },
    ],
    balanceColumns = [
      { title: '流水号', dataIndex: 'flowNo' },
      { title: '变动金额', dataIndex: 'amountChange' },
      { title: '变动后余额', dataIndex: 'balanceAfter' },
      { title: '时间', dataIndex: 'occurredTime' },
      { title: '操作人', dataIndex: 'operator' },
      { title: '原因', dataIndex: 'remark' },
    ],
    pointsColumns = [
      { title: '流水号', dataIndex: 'flowNo' },
      { title: '积分变化', dataIndex: 'pointsChange' },
      { title: '变动后积分', dataIndex: 'pointsAfter' },
      { title: '时间', dataIndex: 'occurredTime' },
      { title: '操作人', dataIndex: 'operator' },
      { title: '原因', dataIndex: 'remark' },
    ];
  async function loadRecords() {
    if (!memberId.value) return;
    [summary.value, flows.value] = await Promise.all([getMemberConsumptionSummary(memberId.value), getMemberFlows(memberId.value)]);
    sales.value = (await listMemberConsumption(memberId.value, { pageNo: 1, pageSize: 100 })).records;
  }
  function openAdjust() {
    Object.assign(adjust, { balanceChange: 0, pointsChange: 0, reason: '' });
    adjustVisible.value = true;
  }
  async function submitAdjust() {
    if (!adjust.reason?.trim()) {
      message.warning('请填写调整原因');
      return;
    }
    await adjustMember({ memberId: memberId.value, ...adjust });
    message.success('调整成功并已生成流水');
    adjustVisible.value = false;
    await loadRecords();
  }
  onMounted(async () => {
    const data: any[] = await listEnabledMasterData('member');
    members.value = data.map((v) => ({ label: `${v.memberName}（${v.mobile}）`, value: v.id }));
  });
</script>
<style scoped>
  .mb {
    margin-bottom: 16px;
  }
</style>
