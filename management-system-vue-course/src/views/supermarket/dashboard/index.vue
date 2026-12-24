<template>
  <div class="dashboard-page">
    <div class="hero">
      <div><div class="eyebrow">SUPERMARKET OVERVIEW</div><h1>超市工作台</h1><p>{{ todayText }} · 门店经营与库存风险一览</p></div>
      <a-button :loading="loading" class="refresh-button" @click="load"><ReloadOutlined /> 刷新数据</a-button>
    </div>
    <a-alert v-if="error" type="error" show-icon closable :message="error" class="error-alert" />
    <a-spin :spinning="loading">
      <a-row :gutter="[16, 16]">
        <a-col v-for="card in metrics" :key="card.title" :xs="24" :sm="12" :xl="6">
          <a-card :bordered="false" class="metric-card">
            <div class="metric-icon" :class="card.tone"><component :is="card.icon" /></div>
            <div class="metric-content"><span>{{ card.title }}</span><strong>{{ card.prefix }}{{ card.value }}</strong><small>{{ card.note }}</small></div>
          </a-card>
        </a-col>
      </a-row>
      <a-row :gutter="[16, 16]" class="content-row">
        <a-col :xs="24" :xl="15"><a-card :bordered="false" class="panel-card">
          <template #title><div class="panel-title"><span>近 7 日净销售趋势</span><small>已完成销售扣除退回</small></div></template>
          <div v-if="trend.length" class="trend-chart">
            <div v-for="item in trend" :key="item.date" class="trend-item"><div class="bar-track"><div class="bar" :style="{ height: item.height + '%' }"><span>¥{{ money(item.value) }}</span></div></div><div class="bar-date">{{ item.label }}</div></div>
          </div><a-empty v-else :image="simpleImage" description="近 7 日暂无已完成销售" />
        </a-card></a-col>
        <a-col :xs="24" :xl="9"><a-card :bordered="false" class="panel-card">
          <template #title><div class="panel-title"><span>近 30 日畅销商品</span><a @click="go('/supermarket/report')">查看报表</a></div></template>
          <div v-if="data.bestSelling?.length" class="ranking-list"><div v-for="(item,index) in data.bestSelling" :key="item.productId" class="ranking-item"><b>{{ index + 1 }}</b><div><strong>{{ item.productName }}</strong><small>{{ item.barcode }}</small></div><span>{{ quantity(item.netQuantity) }}</span></div></div>
          <a-empty v-else :image="simpleImage" description="暂无销售排行" />
        </a-card></a-col>
      </a-row>
      <a-row :gutter="[16, 16]" class="content-row">
        <a-col :xs="24" :xl="12"><a-card :bordered="false" class="panel-card warning-panel">
          <template #title><div class="panel-title"><span><WarningOutlined /> 低库存预警</span><a @click="go('/supermarket/inventory')">进入库存中心</a></div></template>
          <a-table size="small" row-key="productId" :columns="stockColumns" :data-source="data.lowStockItems" :pagination="false"><template #bodyCell="{ column, record }"><template v-if="column.key === 'stock'"><span class="danger-text">{{ quantity(record.totalQuantity) }}</span> / {{ quantity(record.warningStock) }}</template></template></a-table>
        </a-card></a-col>
        <a-col :xs="24" :xl="12"><a-card :bordered="false" class="panel-card expiry-panel">
          <template #title><div class="panel-title"><span><ClockCircleOutlined /> 30 天临期提醒</span><a @click="go('/supermarket/inventory')">查看全部</a></div></template>
          <a-table size="small" row-key="id" :columns="expiryColumns" :data-source="data.expiringBatches" :pagination="false"><template #bodyCell="{ column, record }"><template v-if="column.key === 'days'"><a-tag color="orange">{{ record.daysToExpiry }} 天</a-tag></template></template></a-table>
        </a-card></a-col>
      </a-row>
    </a-spin>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import dayjs from 'dayjs';
import { Empty } from 'ant-design-vue';
import { ClockCircleOutlined, DollarOutlined, FileDoneOutlined, InboxOutlined, ReloadOutlined, WarningOutlined } from '@ant-design/icons-vue';
import { getDashboardOverview, type DashboardOverview } from '/@/api/supermarket';

const router=useRouter(),loading=ref(false),error=ref(''),simpleImage=Empty.PRESENTED_IMAGE_SIMPLE;
const data=reactive<DashboardOverview>({todaySalesAmount:0,todayReturnAmount:0,todayNetSalesAmount:0,todayDocumentCount:0,lowStockCount:0,expiringBatchCount:0,salesTrend:[],bestSelling:[],lowStockItems:[],expiringBatches:[]});
const todayText=dayjs().format('YYYY年M月D日');
const metrics=computed(()=>[
  {title:'今日净销售额',value:money(data.todayNetSalesAmount),prefix:'¥',note:`销售 ¥${money(data.todaySalesAmount)} · 退回 ¥${money(data.todayReturnAmount)}`,tone:'blue',icon:DollarOutlined},
  {title:'今日销售出库单',value:data.todayDocumentCount||0,prefix:'',note:'仅统计已完成单据',tone:'green',icon:FileDoneOutlined},
  {title:'低库存商品',value:data.lowStockCount||0,prefix:'',note:'库存小于等于预警值',tone:'red',icon:InboxOutlined},
  {title:'临期库存批次',value:data.expiringBatchCount||0,prefix:'',note:'未来 30 天内到期',tone:'orange',icon:ClockCircleOutlined},
]);
const trend=computed(()=>{const map=new Map((data.salesTrend||[]).map(v=>[v.reportDate,Number(v.netSalesAmount||0)]));const rows=Array.from({length:7},(_,i)=>{const date=dayjs().subtract(6-i,'day').format('YYYY-MM-DD');return{date,label:dayjs(date).format('MM/DD'),value:map.get(date)||0};});const max=Math.max(...rows.map(v=>Math.max(v.value,0)),0);return max?rows.map(v=>({...v,height:Math.max(8,Math.round(Math.max(v.value,0)*100/max))})):[];});
const stockColumns=[{title:'商品',dataIndex:'productName',ellipsis:true},{title:'条码',dataIndex:'barcode',ellipsis:true},{title:'库存 / 预警值',key:'stock',width:140}];
const expiryColumns=[{title:'商品',dataIndex:'productName',ellipsis:true},{title:'批次',dataIndex:'batchNo',ellipsis:true},{title:'到期日',dataIndex:'expiryDate',width:110},{title:'剩余',key:'days',width:80}];
async function load(){loading.value=true;error.value='';try{Object.assign(data,await getDashboardOverview());}catch(e:any){error.value=e?.message||'工作台数据加载失败，请稍后重试';}finally{loading.value=false;}}
const money=(value:any)=>Number(value||0).toFixed(2);const quantity=(value:any)=>Number(value||0).toLocaleString('zh-CN',{maximumFractionDigits:3});const go=(path:string)=>router.push(path);onMounted(load);
</script>

<style scoped lang="less">
.dashboard-page{min-height:100%;padding:20px;background:#f4f7fb}.hero{display:flex;align-items:center;justify-content:space-between;margin-bottom:18px;padding:22px 26px;color:#fff;border-radius:14px;background:linear-gradient(120deg,#1677ff 0%,#2457c5 62%,#4935a3 100%);box-shadow:0 10px 28px rgba(22,119,255,.2)}.hero h1{margin:2px 0 4px;color:#fff;font-size:27px}.hero p{margin:0;color:rgba(255,255,255,.78)}.eyebrow{font-size:11px;letter-spacing:1.8px;color:rgba(255,255,255,.66)}.refresh-button{color:#fff;border-color:rgba(255,255,255,.45);background:rgba(255,255,255,.12)}.error-alert{margin-bottom:16px}.metric-card,.panel-card{height:100%;border-radius:12px;box-shadow:0 4px 18px rgba(31,56,88,.06)}.metric-card :deep(.ant-card-body){display:flex;align-items:center;padding:22px}.metric-icon{display:flex;align-items:center;justify-content:center;width:50px;height:50px;margin-right:16px;border-radius:14px;font-size:23px}.metric-icon.blue{color:#1677ff;background:#eaf3ff}.metric-icon.green{color:#19a974;background:#e9f8f2}.metric-icon.red{color:#e34d59;background:#fff0f1}.metric-icon.orange{color:#ed8b22;background:#fff5e8}.metric-content{min-width:0;display:flex;flex-direction:column}.metric-content span{color:#718096}.metric-content strong{margin:3px 0;font-size:25px;color:#17233d}.metric-content small{overflow:hidden;color:#9aa5b5;white-space:nowrap;text-overflow:ellipsis}.content-row{margin-top:16px}.panel-card{min-height:330px}.panel-title{display:flex;align-items:center;justify-content:space-between}.panel-title>span{font-weight:600}.panel-title small{font-weight:400;color:#98a2b3}.trend-chart{display:flex;height:238px;align-items:flex-end;gap:14px;padding:18px 8px 0}.trend-item{display:flex;flex:1;height:100%;flex-direction:column;justify-content:flex-end;align-items:center}.bar-track{display:flex;width:100%;height:190px;align-items:flex-end;justify-content:center;border-bottom:1px solid #edf0f5;background:linear-gradient(to top,rgba(236,240,246,.7) 1px,transparent 1px);background-size:100% 25%}.bar{position:relative;width:min(42px,70%);min-height:8px;border-radius:7px 7px 2px 2px;background:linear-gradient(180deg,#65a6ff,#1677ff);transition:height .3s}.bar span{position:absolute;top:-24px;left:50%;font-size:11px;color:#68758a;white-space:nowrap;transform:translateX(-50%)}.bar-date{margin-top:10px;color:#8994a5}.ranking-item{display:flex;align-items:center;gap:12px;padding:12px 4px;border-bottom:1px solid #f0f2f5}.ranking-item:last-child{border:0}.ranking-item>b{display:flex;width:26px;height:26px;align-items:center;justify-content:center;border-radius:8px;color:#667085;background:#f0f3f8}.ranking-item:nth-child(-n+3)>b{color:#fff;background:#1677ff}.ranking-item>div{min-width:0;display:flex;flex:1;flex-direction:column}.ranking-item strong,.ranking-item small{overflow:hidden;white-space:nowrap;text-overflow:ellipsis}.ranking-item small{color:#98a2b3}.ranking-item>span{font-weight:600;color:#1677ff}.danger-text{font-weight:600;color:#e34d59}.warning-panel :deep(.ant-card-head){border-top:3px solid #e34d59}.expiry-panel :deep(.ant-card-head){border-top:3px solid #ed8b22}@media(max-width:767px){.dashboard-page{padding:12px}.hero{align-items:flex-start;padding:18px}.refresh-button{margin-left:12px}.metric-card :deep(.ant-card-body){padding:18px}.panel-title small{display:none}.trend-chart{gap:5px}.bar span{display:none}}
</style>
