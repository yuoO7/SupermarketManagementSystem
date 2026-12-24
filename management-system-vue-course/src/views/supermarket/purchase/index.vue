<template>
  <PageWrapper title="采购管理">
    <a-tabs v-model:activeKey="tab">
      <a-tab-pane key="orders" tab="采购单">
        <a-card :bordered="false">
          <a-form layout="inline" :model="query" class="search-form">
            <a-form-item label="采购单号"><a-input v-model:value="query.orderNo" allow-clear @pressEnter="load" /></a-form-item>
            <a-form-item label="供应商"><a-select v-model:value="query.supplierId" :options="supplierOptions" allow-clear show-search option-filter-prop="label" class="select" /></a-form-item>
            <a-form-item label="状态"><a-select v-model:value="query.status" :options="statusOptions" allow-clear class="status-select" /></a-form-item>
            <a-form-item><a-button type="primary" @click="load">查询</a-button><a-button class="ml" @click="resetQuery">重置</a-button></a-form-item>
          </a-form>
          <a-button v-auth="'supermarket:purchase:add'" type="primary" class="mb" @click="openCreate">新建采购单</a-button>
          <a-table row-key="id" :columns="columns" :data-source="orders" :loading="loading" :pagination="pagination" @change="tableChange">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'supplier'">{{ supplierName(record.supplierId) }}</template>
              <template v-else-if="column.key === 'amount'">¥{{ money(record.totalAmount) }}</template>
              <template v-else-if="column.key === 'status'"><a-tag :color="statusColor[record.status]">{{ statusText[record.status] }}</a-tag></template>
              <template v-else-if="column.key === 'action'">
                <a-button type="link" size="small" @click="showDetail(record.id)">详情</a-button>
                <a-button v-if="record.status === 'DRAFT'" v-auth="'supermarket:purchase:edit'" type="link" size="small" @click="openEdit(record.id)">编辑</a-button>
                <a-popconfirm v-if="record.status === 'DRAFT'" title="提交后不可修改，确定提交？" @confirm="submit(record.id)"><a-button v-auth="'supermarket:purchase:submit'" type="link" size="small">提交</a-button></a-popconfirm>
                <a-popconfirm v-if="record.status === 'DRAFT'" title="确定取消该采购单？" @confirm="cancel(record.id)"><a-button v-auth="'supermarket:purchase:cancel'" type="link" danger size="small">取消</a-button></a-popconfirm>
                <a-button v-if="record.status === 'SUBMITTED' && Number(record.receivedQuantity || 0) === 0" v-auth="'supermarket:purchase:stockIn'" type="link" size="small" @click="openReceive(record.id)">到货登记</a-button>
                <a-tag v-else-if="record.status === 'SUBMITTED'" color="blue">待入库审核</a-tag>
              </template>
            </template>
          </a-table>
        </a-card>
      </a-tab-pane>
      <a-tab-pane key="stockIns" tab="入库审核">
        <a-card :bordered="false">
          <a-alert message="到货登记不会改变库存；审核通过后才会同时增加库存、生成流水和供应商应付。" type="info" show-icon class="mb" />
          <a-table row-key="id" :columns="stockInColumns" :data-source="stockIns" :loading="stockInLoading" :pagination="stockInPage" @change="stockInTableChange">
            <template #bodyCell="{ column, record }"><template v-if="column.key === 'supplier'">{{ supplierName(record.supplierId) }}</template><template v-else-if="column.key === 'amount'">¥{{ money(record.totalAmount) }}</template><template v-else-if="column.key === 'stockStatus'"><a-tag :color="record.status === 'SUBMITTED' ? 'blue' : 'green'">{{ record.status === 'SUBMITTED' ? '待审核' : '已完成' }}</a-tag></template><template v-else-if="column.key === 'audit'"><a-popconfirm v-if="record.status === 'SUBMITTED'" title="审核后将增加库存并生成应付，确定通过？" @confirm="audit(record.id)"><a-button v-auth="'supermarket:purchase:audit'" type="link">审核入库</a-button></a-popconfirm><span v-else>{{ record.completedBy || '-' }}</span></template></template>
          </a-table>
        </a-card>
      </a-tab-pane>
      <a-tab-pane key="payables" tab="供应商应付">
        <a-card :bordered="false">
          <a-form layout="inline" class="search-form"><a-form-item label="供应商"><a-select v-model:value="payableSupplier" :options="supplierOptions" allow-clear show-search option-filter-prop="label" class="select" /></a-form-item><a-form-item><a-button type="primary" @click="loadPayables">查询</a-button></a-form-item></a-form>
          <a-table row-key="id" :columns="payableColumns" :data-source="payables" :loading="payableLoading" :pagination="payablePage" @change="payableTableChange">
            <template #bodyCell="{ column, record }"><template v-if="column.key === 'supplier'">{{ supplierName(record.supplierId) }}</template><template v-else-if="column.key === 'money'">¥{{ money(record[column.dataIndex]) }}</template><template v-else-if="column.key === 'payStatus'"><a-tag color="orange">{{ record.status === 'UNPAID' ? '未付款' : record.status }}</a-tag></template></template>
          </a-table>
        </a-card>
      </a-tab-pane>
    </a-tabs>

    <a-modal v-model:open="editVisible" :title="form.id ? '编辑采购单' : '新建采购单'" width="960px" :confirm-loading="saving" @ok="save">
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 7 }">
        <a-row :gutter="16"><a-col :span="8"><a-form-item label="供应商" name="supplierId"><a-select v-model:value="form.supplierId" :options="supplierOptions" show-search option-filter-prop="label" @change="onSupplierChange" /></a-form-item></a-col><a-col :span="8"><a-form-item label="采购日期" name="orderDate"><a-date-picker v-model:value="form.orderDate" value-format="YYYY-MM-DD" class="full" /></a-form-item></a-col><a-col :span="8"><a-form-item label="预计到货"><a-date-picker v-model:value="form.expectedDate" value-format="YYYY-MM-DD" class="full" /></a-form-item></a-col></a-row>
        <a-form-item label="备注" :label-col="{ span: 2 }" :wrapper-col="{ span: 22 }"><a-input v-model:value="form.remark" /></a-form-item>
      </a-form>
      <div class="line-head"><b>采购明细</b><a-button type="dashed" @click="addLine">添加商品</a-button></div>
      <a-table row-key="key" :columns="lineColumns" :data-source="lines" :pagination="false" size="small">
        <template #bodyCell="{ column, record, index }"><template v-if="column.key === 'product'"><a-select v-model:value="record.productId" :options="productOptions" show-search option-filter-prop="label" class="full" @change="selectProduct(record)" /></template><template v-else-if="column.key === 'quantity'"><a-input-number v-model:value="record.quantity" :min="1" :precision="0" class="full" /></template><template v-else-if="column.key === 'cost'"><a-input-number v-model:value="record.unitCost" :min="0" :precision="2" class="full" disabled /></template><template v-else-if="column.key === 'amount'">¥{{ money(record.quantity * record.unitCost) }}</template><template v-else-if="column.key === 'action'"><a-button type="link" danger @click="lines.splice(index, 1)">移除</a-button></template></template>
      </a-table>
      <div class="total">合计 {{ totalQuantity.toFixed(0) }} 件，¥{{ money(totalAmount) }}</div>
    </a-modal>

    <a-modal v-model:open="detailVisible" title="采购单详情" width="850px" :footer="null">
      <a-descriptions v-if="detail.order" bordered size="small" :column="3"><a-descriptions-item label="采购单号">{{ detail.order.orderNo }}</a-descriptions-item><a-descriptions-item label="供应商">{{ supplierName(detail.order.supplierId) }}</a-descriptions-item><a-descriptions-item label="状态">{{ statusText[detail.order.status] }}</a-descriptions-item><a-descriptions-item label="采购日期">{{ detail.order.orderDate }}</a-descriptions-item><a-descriptions-item label="预计到货">{{ detail.order.expectedDate || '-' }}</a-descriptions-item><a-descriptions-item label="总金额">¥{{ money(detail.order.totalAmount) }}</a-descriptions-item></a-descriptions>
      <a-table class="mt" row-key="id" :columns="detailColumns" :data-source="detail.items" :pagination="false" size="small"><template #bodyCell="{ column, record }"><template v-if="column.key === 'product'">{{ productName(record.productId) }}</template><template v-else-if="column.key === 'amount'">¥{{ money(record.amount) }}</template></template></a-table>
    </a-modal>

    <a-modal v-model:open="receiveVisible" title="整单到货入库" width="1000px" ok-text="确认入库" :confirm-loading="receiving" @ok="receive">
      <a-alert message="确认后将同时生成批次库存、库存流水和供应商应付；任一步失败均会整体回滚。" type="info" show-icon class="mb" />
      <a-row :gutter="16"><a-col :span="8"><a-form-item label="应付到期日"><a-date-picker v-model:value="receiveForm.dueDate" value-format="YYYY-MM-DD" class="full" /></a-form-item></a-col><a-col :span="16"><a-form-item label="入库备注"><a-input v-model:value="receiveForm.remark" /></a-form-item></a-col></a-row>
      <a-table row-key="purchaseOrderItemId" :columns="receiveColumns" :data-source="receiveLines" :pagination="false" size="small">
        <template #bodyCell="{ column, record }"><template v-if="column.key === 'product'">{{ productName(record.productId) }}</template><template v-else-if="column.key === 'cost'"><a-input-number v-model:value="record.unitCost" :min="0" :precision="2" class="full" /></template><template v-else-if="column.key === 'batch'"><a-input v-model:value="record.batchNo" maxlength="64" /></template><template v-else-if="column.key === 'production'"><a-date-picker v-model:value="record.productionDate" value-format="YYYY-MM-DD" class="full" @change="onProductionDateChange(record)" /></template><template v-else-if="column.key === 'expiry'"><a-date-picker v-model:value="record.expiryDate" value-format="YYYY-MM-DD" class="full" disabled /></template></template>
      </a-table>
    </a-modal>
  </PageWrapper>
</template>

<script lang="ts" setup>
  import { computed, onMounted, reactive, ref, watch } from 'vue';
  import dayjs from 'dayjs';
  import { message } from 'ant-design-vue';
  import { PageWrapper } from '/@/components/Page';
  import { auditStockIn, cancelPurchase, getPurchaseOrder, listEnabledMasterData, listPurchaseOrders, listStockIns, listSupplierPayables, receivePurchase, savePurchaseDraft, submitPurchase } from '/@/api/supermarket';
  const tab=ref('orders'), loading=ref(false), stockInLoading=ref(false), payableLoading=ref(false), saving=ref(false), receiving=ref(false), editVisible=ref(false), detailVisible=ref(false), receiveVisible=ref(false), formRef=ref();
  const orders=ref<any[]>([]), stockIns=ref<any[]>([]), payables=ref<any[]>([]), suppliers=ref<any[]>([]), products=ref<any[]>([]), lines=ref<any[]>([]), receiveLines=ref<any[]>([]), payableSupplier=ref<string>();
  const query=reactive<any>({}), form=reactive<any>({}), detail=reactive<any>({order:null,items:[]}), receiveForm=reactive<any>({});
  const pagination=reactive({current:1,pageSize:10,total:0,showSizeChanger:true}), stockInPage=reactive({current:1,pageSize:10,total:0,showSizeChanger:true}), payablePage=reactive({current:1,pageSize:10,total:0,showSizeChanger:true});
  const statusText:Record<string,string>={DRAFT:'草稿',SUBMITTED:'已提交',COMPLETED:'已入库',CANCELLED:'已取消'}, statusColor:Record<string,string>={DRAFT:'default',SUBMITTED:'blue',COMPLETED:'green',CANCELLED:'red'};
  const statusOptions=Object.entries(statusText).map(([value,label])=>({value,label})), supplierOptions=computed(()=>suppliers.value.map(v=>({label:v.supplierName,value:v.id}))), productOptions=computed(()=>products.value.filter(v=>!form.supplierId||v.defaultSupplierId===form.supplierId).map(v=>({label:`${v.productName}（${v.barcode}）`,value:v.id})));
  const totalQuantity=computed(()=>lines.value.reduce((s,v)=>s+Number(v.quantity||0),0)), totalAmount=computed(()=>lines.value.reduce((s,v)=>s+Number(v.quantity||0)*Number(v.unitCost||0),0));
  const rules={supplierId:[{required:true,message:'请选择供应商'}],orderDate:[{required:true,message:'请选择采购日期'}]};
  const columns=[{title:'采购单号',dataIndex:'orderNo',width:190},{title:'供应商',key:'supplier',width:150},{title:'采购日期',dataIndex:'orderDate',width:110},{title:'数量',dataIndex:'totalQuantity',width:90},{title:'金额',key:'amount',width:110},{title:'状态',key:'status',width:90},{title:'操作',key:'action',fixed:'right',width:260}];
  const lineColumns=[{title:'商品',key:'product',width:330},{title:'数量',key:'quantity',width:130},{title:'采购单价',key:'cost',width:130},{title:'金额',key:'amount',width:120},{title:'操作',key:'action',width:80}], detailColumns=[{title:'商品',key:'product'},{title:'数量',dataIndex:'quantity'},{title:'采购单价',dataIndex:'unitCost'},{title:'金额',key:'amount'}];
  const receiveColumns=[{title:'商品',key:'product',width:170},{title:'数量',dataIndex:'quantity',width:80},{title:'采购成本',key:'cost',width:120},{title:'批次号',key:'batch',width:140},{title:'生产日期',key:'production',width:145},{title:'到期日期',key:'expiry',width:145}];
  const stockInColumns=[{title:'入库单号',dataIndex:'stockInNo'},{title:'供应商',key:'supplier'},{title:'登记时间',dataIndex:'stockInDate'},{title:'数量',dataIndex:'totalQuantity'},{title:'成本金额',key:'amount'},{title:'应付到期日',dataIndex:'payableDueDate'},{title:'状态',key:'stockStatus'},{title:'审核操作',key:'audit'}];
  const payableColumns=[{title:'应付单号',dataIndex:'payableNo'},{title:'供应商',key:'supplier'},{title:'入库单号',dataIndex:'stockInNo'},{title:'应付日期',dataIndex:'payableDate'},{title:'到期日',dataIndex:'dueDate'},{title:'应付金额',dataIndex:'payableAmount',key:'money'},{title:'未付金额',dataIndex:'outstandingAmount',key:'money'},{title:'状态',key:'payStatus'}];
  async function load(){loading.value=true;try{const d=await listPurchaseOrders({...query,pageNo:pagination.current,pageSize:pagination.pageSize});orders.value=d.records;pagination.total=d.total;}finally{loading.value=false;}}
  async function loadPayables(){payableLoading.value=true;try{const d=await listSupplierPayables({supplierId:payableSupplier.value,pageNo:payablePage.current,pageSize:payablePage.pageSize});payables.value=d.records;payablePage.total=d.total;}finally{payableLoading.value=false;}}
  async function loadStockIns(){stockInLoading.value=true;try{const d=await listStockIns({pageNo:stockInPage.current,pageSize:stockInPage.pageSize});stockIns.value=d.records;stockInPage.total=d.total;}finally{stockInLoading.value=false;}}
  function resetQuery(){Object.keys(query).forEach(k=>delete query[k]);pagination.current=1;load();} function resetForm(){Object.keys(form).forEach(k=>delete form[k]);Object.assign(form,{orderDate:dayjs().format('YYYY-MM-DD')});lines.value=[];addLine();}
  function openCreate(){resetForm();editVisible.value=true;} async function openEdit(id:string){const d=await getPurchaseOrder(id);resetForm();Object.assign(form,d.order);lines.value=d.items.map(v=>({...v,key:v.id}));editVisible.value=true;}
  function addLine(){lines.value.push({key:`${Date.now()}-${Math.random()}`,quantity:1,unitCost:0});} function selectProduct(line:any){const p=products.value.find(v=>v.id===line.productId);if(p)line.unitCost=Number(p.purchasePrice||0);}
  function onSupplierChange(){lines.value=lines.value.filter(v=>!v.productId||products.value.find(p=>p.id===v.productId)?.defaultSupplierId===form.supplierId);}
  function onProductionDateChange(line:any){const p=products.value.find(v=>v.id===line.productId);const days=Number(p?.shelfLifeDays||0);line.expiryDate=line.productionDate&&days>0?dayjs(line.productionDate).add(days,'day').format('YYYY-MM-DD'):undefined;}
  async function save(){await formRef.value.validate();if(!lines.value.length||lines.value.some(v=>!v.productId||Number(v.quantity)<=0||Number(v.unitCost)<0)){message.warning('请完整填写采购明细');return;}if(new Set(lines.value.map(v=>v.productId)).size!==lines.value.length){message.warning('采购明细不能包含重复商品');return;}if(lines.value.some(v=>{const p=products.value.find(x=>x.id===v.productId);return p&&p.defaultSupplierId!==form.supplierId;})){message.warning('采购明细包含非当前供应商的商品');return;}saving.value=true;try{await savePurchaseDraft({...form},lines.value.map(({key,...v})=>v));message.success('草稿保存成功');editVisible.value=false;load();}finally{saving.value=false;}}
  async function submit(id:string){await submitPurchase(id);message.success('提交成功');load();} async function cancel(id:string){await cancelPurchase(id);message.success('取消成功');load();} async function showDetail(id:string){const d=await getPurchaseOrder(id);detail.order=d.order;detail.items=d.items;detailVisible.value=true;}
  async function openReceive(id:string){const d=await getPurchaseOrder(id);Object.keys(receiveForm).forEach(k=>delete receiveForm[k]);receiveForm.purchaseOrderId=id;receiveLines.value=d.items.map(v=>({purchaseOrderItemId:v.id,productId:v.productId,quantity:v.quantity,unitCost:v.unitCost,batchNo:''}));receiveVisible.value=true;}
  async function receive(){if(receiveLines.value.some(v=>!v.batchNo||Number(v.unitCost)<0)){message.warning('请填写全部批次号和采购成本');return;}for(const line of receiveLines.value){const p=products.value.find(v=>v.id===line.productId);if(Number(p?.shelfLifeDays||0)>0&&!line.expiryDate){message.warning(`${p.productName} 有保质期，请先选择生产日期以生成到期日期`);return;}}receiving.value=true;try{await receivePurchase({...receiveForm,items:receiveLines.value});message.success('到货登记成功，请在“入库审核”中审核');receiveVisible.value=false;tab.value='stockIns';loadStockIns();}finally{receiving.value=false;}}
  async function audit(id:string){await auditStockIn(id);message.success('审核成功，库存、流水和应付已同步生成');await Promise.all([loadStockIns(),load(),loadPayables()]);}
  function tableChange(p:any){pagination.current=p.current;pagination.pageSize=p.pageSize;load();} function stockInTableChange(p:any){stockInPage.current=p.current;stockInPage.pageSize=p.pageSize;loadStockIns();} function payableTableChange(p:any){payablePage.current=p.current;payablePage.pageSize=p.pageSize;loadPayables();} function supplierName(id:string){return suppliers.value.find(v=>v.id===id)?.supplierName||id;} function productName(id:string){return products.value.find(v=>v.id===id)?.productName||id;} function money(v:any){return Number(v||0).toFixed(2);}
  watch(tab,v=>{if(v==='stockIns')loadStockIns();if(v==='payables')loadPayables();}); onMounted(async()=>{[suppliers.value,products.value]=await Promise.all([listEnabledMasterData('supplier'),listEnabledMasterData('product')]);load();});
</script>
<style scoped>.search-form{margin-bottom:16px}.select{width:180px}.status-select{width:130px}.full{width:100%}.ml{margin-left:8px}.mb{margin-bottom:12px}.mt{margin-top:12px}.line-head{display:flex;justify-content:space-between;align-items:center;margin:8px 0 12px}.total{text-align:right;font-weight:600;margin-top:12px}</style>
