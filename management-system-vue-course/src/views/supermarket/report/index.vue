<template>
  <div class="report-page"><a-card :bordered="false">
    <a-form layout="inline" class="filters">
      <a-form-item v-if="tab !== 'slow'" label="日期"><a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DD" /></a-form-item>
      <a-form-item v-if="tab === 'best'" label="排序"><a-select v-model:value="sortBy" style="width:120px"><a-select-option value="QUANTITY">按销量</a-select-option><a-select-option value="AMOUNT">按销售额</a-select-option></a-select></a-form-item>
      <a-form-item v-if="tab === 'slow'" label="无销售天数"><a-input-number v-model:value="slowDays" :min="1" :max="3650" /></a-form-item>
      <a-form-item v-if="tab === 'ledger'" label="业务类型"><a-select v-model:value="businessType" allow-clear style="width:150px"><a-select-option v-for="item in businessTypes" :key="item.value" :value="item.value">{{ item.label }}</a-select-option></a-select></a-form-item>
      <a-form-item><a-space><a-button type="primary" :loading="loading" @click="load">查询</a-button><a-button v-auth="'supermarket:report:export'" @click="exportExcel">导出 Excel</a-button></a-space></a-form-item>
    </a-form>
    <a-tabs v-model:activeKey="tab" @change="load">
      <a-tab-pane key="daily" tab="营业日报"><a-table row-key="reportDate" :columns="dailyColumns" :data-source="rows" :loading="loading" :pagination="false"><template #bodyCell="{column,record}"><template v-if="column.key==='money'">¥{{ money(record[column.dataIndex]) }}</template></template></a-table></a-tab-pane>
      <a-tab-pane key="best" tab="畅销商品"><a-table row-key="productId" :columns="bestColumns" :data-source="rows" :loading="loading" :pagination="false"><template #bodyCell="{column,record}"><template v-if="column.key==='money'">¥{{ money(record[column.dataIndex]) }}</template></template></a-table></a-tab-pane>
      <a-tab-pane key="slow" tab="滞销商品"><a-alert class="hint" type="info" show-icon message="指定天数内无已完成销售且当前仍有库存的商品。"/><a-table row-key="productId" :columns="slowColumns" :data-source="rows" :loading="loading" :pagination="false" /></a-tab-pane>
      <a-tab-pane key="profit" tab="毛利"><a-table row-key="productId" :columns="profitColumns" :data-source="rows" :loading="loading" :pagination="false"><template #bodyCell="{column,record}"><template v-if="column.key==='money'">¥{{ money(record[column.dataIndex]) }}</template><template v-else-if="column.key==='rate'">{{ money(record.grossMarginRate) }}%</template></template></a-table></a-tab-pane>
      <a-tab-pane key="ledger" tab="库存台账"><a-table row-key="id" :columns="ledgerColumns" :data-source="rows" :loading="loading" :pagination="page" @change="pageChange"><template #bodyCell="{column,record}"><template v-if="column.key==='type'">{{ typeName(record.businessType) }}</template><template v-else-if="column.key==='money'">¥{{ money(record[column.dataIndex]) }}</template></template></a-table></a-tab-pane>
    </a-tabs>
  </a-card></div>
</template>
<script lang="ts" setup>
import { onMounted, reactive, ref } from 'vue';
import dayjs from 'dayjs';
import { useMethods } from '/@/hooks/system/useMethods';
import { getDailySalesReport,getBestSellingReport,getSlowMovingReport,getGrossProfitReport,getInventoryLedgerReport,reportExportUrl } from '/@/api/supermarket';
const tab=ref('daily'),loading=ref(false),rows=ref<any[]>([]),dateRange=ref<[string,string]>([dayjs().subtract(29,'day').format('YYYY-MM-DD'),dayjs().format('YYYY-MM-DD')]),sortBy=ref('QUANTITY'),slowDays=ref(30),businessType=ref<string>();
const page=reactive({current:1,pageSize:10,total:0,showSizeChanger:true});const {handleExportXls}=useMethods();
const businessTypes=[{value:'OPENING',label:'期初库存'},{value:'STOCK_IN',label:'采购入库'},{value:'SALE_OUT',label:'销售出库'},{value:'SALE_RETURN',label:'销售退回'},{value:'LOSS',label:'报损'},{value:'STOCKTAKE',label:'盘点调整'}];
const dailyColumns=[{title:'日期',dataIndex:'reportDate'},{title:'销售额',dataIndex:'salesAmount',key:'money'},{title:'退回额',dataIndex:'returnAmount',key:'money'},{title:'净销售额',dataIndex:'netSalesAmount',key:'money'},{title:'销售单据数',dataIndex:'documentCount'},{title:'平均单据金额',dataIndex:'averageDocumentAmount',key:'money'}];
const bestColumns=[{title:'条码',dataIndex:'barcode'},{title:'商品',dataIndex:'productName'},{title:'销售数量',dataIndex:'salesQuantity'},{title:'退回数量',dataIndex:'returnQuantity'},{title:'净销量',dataIndex:'netQuantity'},{title:'净销售额',dataIndex:'netSalesAmount',key:'money'}];
const slowColumns=[{title:'条码',dataIndex:'barcode'},{title:'商品',dataIndex:'productName'},{title:'当前库存',dataIndex:'stockQuantity'},{title:'最后销售时间',dataIndex:'lastSaleTime',customRender:({text}:any)=>text||'从未销售'}];
const profitColumns=[{title:'条码',dataIndex:'barcode'},{title:'商品',dataIndex:'productName'},{title:'净销售收入',dataIndex:'netRevenue',key:'money'},{title:'净销售成本',dataIndex:'netCost',key:'money'},{title:'毛利',dataIndex:'grossProfit',key:'money'},{title:'毛利率',dataIndex:'grossMarginRate',key:'rate'}];
const ledgerColumns=[{title:'发生时间',dataIndex:'occurredTime'},{title:'条码',dataIndex:'barcode'},{title:'商品',dataIndex:'productName'},{title:'批次',dataIndex:'batchNo'},{title:'业务类型',dataIndex:'businessType',key:'type'},{title:'业务单号',dataIndex:'businessNo'},{title:'数量变化',dataIndex:'quantityChange'},{title:'结存',dataIndex:'balanceQuantity'},{title:'成本变化',dataIndex:'amountChange',key:'money'},{title:'操作人',dataIndex:'operator'},{title:'原因/备注',dataIndex:'remark'}];
const common=()=>({startDate:dateRange.value?.[0],endDate:dateRange.value?.[1]});
async function load(){loading.value=true;try{if(tab.value==='daily')rows.value=await getDailySalesReport(common());else if(tab.value==='best')rows.value=await getBestSellingReport({...common(),sortBy:sortBy.value,limit:100});else if(tab.value==='slow')rows.value=await getSlowMovingReport({days:slowDays.value});else if(tab.value==='profit')rows.value=await getGrossProfitReport(common());else{const result=await getInventoryLedgerReport({...common(),businessType:businessType.value,pageNo:page.current,pageSize:page.pageSize});rows.value=result.records;page.total=result.total;}}finally{loading.value=false;}}
function exportExcel(){const type={daily:'daily',best:'best-selling',slow:'slow-moving',profit:'gross-profit',ledger:'ledger'}[tab.value] as string;handleExportXls(`超市${tab.value}报表`,reportExportUrl(type),{...common(),sortBy:sortBy.value,limit:500,days:slowDays.value,businessType:businessType.value});}
function pageChange(p:any){page.current=p.current;page.pageSize=p.pageSize;load();}const money=(v:any)=>Number(v||0).toFixed(2);const typeName=(v:string)=>businessTypes.find(x=>x.value===v)?.label||v;onMounted(load);
</script>
<style scoped>.report-page{padding:16px}.filters{margin-bottom:8px}.hint{margin-bottom:12px}</style>
