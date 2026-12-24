import { defHttp } from '/@/utils/http/axios';

export interface SupermarketModuleStatus {
  module: string;
  state: string;
}

enum Api {
  ModuleStatus = '/supermarket/system/status',
}

/** 验证超市业务后端模块是否已加载。 */
export const getSupermarketModuleStatus = () => defHttp.get<SupermarketModuleStatus>({ url: Api.ModuleStatus });

export interface DashboardOverview {
  todaySalesAmount: number;
  todayReturnAmount: number;
  todayNetSalesAmount: number;
  todayDocumentCount: number;
  lowStockCount: number;
  expiringBatchCount: number;
  salesTrend: any[];
  bestSelling: any[];
  lowStockItems: any[];
  expiringBatches: any[];
}
export const getDashboardOverview = () => defHttp.get<DashboardOverview>({ url: '/supermarket/dashboard/overview' });

export type MasterDataKind = 'category' | 'product' | 'supplier' | 'member';
export interface PageResult<T = Record<string, any>> {
  records: T[];
  total: number;
  current: number;
  size: number;
}
const masterUrl = (kind: MasterDataKind, action: string) => `/supermarket/${kind}/${action}`;
export const listMasterData = <T = Record<string, any>>(kind: MasterDataKind, params: Record<string, any>) =>
  defHttp.get<PageResult<T>>({ url: masterUrl(kind, 'list'), params });
export const listEnabledMasterData = <T = Record<string, any>>(kind: MasterDataKind) =>
  defHttp.get<T[]>({ url: masterUrl(kind, kind === 'category' ? 'all' : 'enabled') });
export const saveMasterData = (kind: MasterDataKind, data: Record<string, any>) =>
  data.id ? defHttp.put({ url: masterUrl(kind, 'edit'), data }) : defHttp.post({ url: masterUrl(kind, 'add'), data });
export const deleteMasterData = (kind: MasterDataKind, id: string) => defHttp.delete({ url: masterUrl(kind, 'delete'), params: { id } });

export const getMemberConsumptionSummary = (memberId: string) =>
  defHttp.get<any>({ url: '/supermarket/member/consumption/summary', params: { memberId } });
export const listMemberConsumption = (memberId: string, params: Record<string, any>) =>
  defHttp.get<PageResult>({ url: '/supermarket/member/consumption/list', params: { memberId, ...params } });
export const getMemberFlows = (memberId: string) => defHttp.get<any>({ url: '/supermarket/member/flows', params: { memberId } });
export const adjustMember = (data: Record<string, any>) => defHttp.post({ url: '/supermarket/member/adjust', data });
export const listSupplierReconcilePayables = (params: Record<string, any>) =>
  defHttp.get<PageResult<SupplierPayable>>({ url: '/supermarket/supplier/payable/list', params });
export const listSupplierPayments = (params: Record<string, any>) => defHttp.get<PageResult>({ url: '/supermarket/supplier/payment/list', params });
export const registerSupplierPayment = (data: Record<string, any>) => defHttp.post({ url: '/supermarket/supplier/payment', data });
export const voidSupplierPayment = (id: string, reason: string) =>
  defHttp.post({ url: '/supermarket/supplier/payment/void', params: { id, reason } }, { joinParamsToUrl: true });

export interface PurchaseItem {
  id?: string;
  purchaseOrderItemId?: string;
  productId: string;
  quantity: number;
  unitCost: number;
  amount?: number;
  batchNo?: string;
  productionDate?: string;
  expiryDate?: string;
}
export interface PurchaseOrder {
  id?: string;
  orderNo?: string;
  supplierId: string;
  orderDate: string;
  expectedDate?: string;
  totalQuantity?: number;
  totalAmount?: number;
  receivedQuantity?: number;
  status?: string;
  remark?: string;
}
export interface SupplierPayable {
  id: string;
  payableNo: string;
  supplierId: string;
  stockInNo: string;
  payableDate: string;
  dueDate?: string;
  payableAmount: number;
  paidAmount: number;
  outstandingAmount: number;
  status: string;
}
export interface StockIn {
  id: string;
  stockInNo: string;
  purchaseOrderId: string;
  supplierId: string;
  stockInDate: string;
  totalQuantity: number;
  totalAmount: number;
  payableDueDate?: string;
  status: string;
  completedBy?: string;
  completedTime?: string;
}
export const listPurchaseOrders = (params: Record<string, any>) =>
  defHttp.get<PageResult<PurchaseOrder>>({ url: '/supermarket/purchase/list', params });
export const getPurchaseOrder = (id: string) =>
  defHttp.get<{ order: PurchaseOrder; items: PurchaseItem[] }>({ url: '/supermarket/purchase/detail', params: { id } });
export const savePurchaseDraft = (order: PurchaseOrder, items: PurchaseItem[]) =>
  defHttp.request({ url: '/supermarket/purchase/draft', method: order.id ? 'PUT' : 'POST', data: { order, items } });
export const submitPurchase = (id: string) => defHttp.post({ url: '/supermarket/purchase/submit', params: { id } }, { joinParamsToUrl: true });
export const cancelPurchase = (id: string) => defHttp.post({ url: '/supermarket/purchase/cancel', params: { id } }, { joinParamsToUrl: true });
export const receivePurchase = (data: Record<string, any>) => defHttp.post({ url: '/supermarket/purchase/receive', data });
export const listStockIns = (params: Record<string, any>) => defHttp.get<PageResult<StockIn>>({ url: '/supermarket/purchase/stock-in/list', params });
export const auditStockIn = (id: string) => defHttp.post({ url: '/supermarket/purchase/stock-in/audit', params: { id } }, { joinParamsToUrl: true });
export const listSupplierPayables = (params: Record<string, any>) =>
  defHttp.get<PageResult<SupplierPayable>>({ url: '/supermarket/purchase/payable/list', params });

export interface SaleItem {
  id?: string;
  productId: string;
  quantity: number;
  unitPrice: number;
  amount?: number;
  unitCost?: number;
  costAmount?: number;
}
export interface SaleOrder {
  id?: string;
  orderNo?: string;
  memberId?: string;
  saleTime?: string;
  totalQuantity?: number;
  totalAmount?: number;
  status?: string;
  completedBy?: string;
  completedTime?: string;
  remark?: string;
}
export interface SaleReturn {
  id?: string;
  returnNo?: string;
  saleOutOrderId: string;
  memberId?: string;
  returnTime?: string;
  totalQuantity?: number;
  refundAmount?: number;
  status?: string;
  completedBy?: string;
  completedTime?: string;
  remark?: string;
}
export const listSaleOrders = (params: Record<string, any>) => defHttp.get<PageResult<SaleOrder>>({ url: '/supermarket/sales/list', params });
export const getSaleOrder = (id: string) =>
  defHttp.get<{ order: SaleOrder; items: SaleItem[] }>({ url: '/supermarket/sales/detail', params: { id } });
export const saveSaleDraft = (order: SaleOrder, items: SaleItem[], priceChangeReason?: string) =>
  defHttp.request({ url: '/supermarket/sales/draft', method: order.id ? 'PUT' : 'POST', data: { order, items, priceChangeReason } });
export const submitSale = (id: string) => defHttp.post({ url: '/supermarket/sales/submit', params: { id } }, { joinParamsToUrl: true });
export const auditSale = (id: string) => defHttp.post({ url: '/supermarket/sales/audit', params: { id } }, { joinParamsToUrl: true });
export const rejectSale = (id: string, reason: string) =>
  defHttp.post({ url: '/supermarket/sales/reject', params: { id, reason } }, { joinParamsToUrl: true });
export const listSaleReturns = (params: Record<string, any>) =>
  defHttp.get<PageResult<SaleReturn>>({ url: '/supermarket/sales/return/list', params });
export const getSaleReturn = (id: string) =>
  defHttp.get<{
    order: SaleReturn;
    items: Array<SaleItem & { saleOutOrderItemId: string; returnQuantity: number; refundAmount: number; batchNo: string }>;
  }>({ url: '/supermarket/sales/return/detail', params: { id } });
export const saveSaleReturnDraft = (order: SaleReturn, items: Array<{ saleOutOrderItemId: string; returnQuantity: number }>) =>
  defHttp.request({ url: '/supermarket/sales/return/draft', method: order.id ? 'PUT' : 'POST', data: { order, items } });
export const submitSaleReturn = (id: string) => defHttp.post({ url: '/supermarket/sales/return/submit', params: { id } }, { joinParamsToUrl: true });
export const auditSaleReturn = (id: string) => defHttp.post({ url: '/supermarket/sales/return/audit', params: { id } }, { joinParamsToUrl: true });
export const rejectSaleReturn = (id: string, reason: string) =>
  defHttp.post({ url: '/supermarket/sales/return/reject', params: { id, reason } }, { joinParamsToUrl: true });

export const listInventorySummary = (params: Record<string, any>) => defHttp.get<PageResult>({ url: '/supermarket/inventory/summary', params });
export const listInventoryBatches = (params: Record<string, any>) => defHttp.get<any[]>({ url: '/supermarket/inventory/batches', params });
export const listLossOrders = (params: Record<string, any>) => defHttp.get<PageResult>({ url: '/supermarket/inventory/loss/list', params });
export const getLossOrder = (id: string) => defHttp.get<any>({ url: '/supermarket/inventory/loss/detail', params: { id } });
export const saveLossDraft = (order: Record<string, any>, items: any[]) =>
  defHttp.request({ url: '/supermarket/inventory/loss/draft', method: order.id ? 'PUT' : 'POST', data: { order, items } });
export const submitLoss = (id: string) => defHttp.post({ url: '/supermarket/inventory/loss/submit', params: { id } }, { joinParamsToUrl: true });
export const auditLoss = (id: string) => defHttp.post({ url: '/supermarket/inventory/loss/audit', params: { id } }, { joinParamsToUrl: true });
export const rejectLoss = (id: string, reason: string) =>
  defHttp.post({ url: '/supermarket/inventory/loss/reject', params: { id, reason } }, { joinParamsToUrl: true });
export const listStocktakes = (params: Record<string, any>) => defHttp.get<PageResult>({ url: '/supermarket/inventory/stocktake/list', params });
export const getStocktake = (id: string) => defHttp.get<any>({ url: '/supermarket/inventory/stocktake/detail', params: { id } });
export const createStocktake = (data: Record<string, any>) => defHttp.post({ url: '/supermarket/inventory/stocktake', data });
export const saveStocktakeCounts = (id: string, items: any[]) =>
  defHttp.put({ url: '/supermarket/inventory/stocktake/counts', params: { id }, data: { items } }, { joinParamsToUrl: true });
export const submitStocktake = (id: string) =>
  defHttp.post({ url: '/supermarket/inventory/stocktake/submit', params: { id } }, { joinParamsToUrl: true });
export const auditStocktake = (id: string) =>
  defHttp.post({ url: '/supermarket/inventory/stocktake/audit', params: { id } }, { joinParamsToUrl: true });
export const cancelStocktake = (id: string) =>
  defHttp.post({ url: '/supermarket/inventory/stocktake/cancel', params: { id } }, { joinParamsToUrl: true });

export const getDailySalesReport = (params: Record<string, any>) => defHttp.get<any[]>({ url: '/supermarket/report/daily', params });
export const getBestSellingReport = (params: Record<string, any>) => defHttp.get<any[]>({ url: '/supermarket/report/best-selling', params });
export const getSlowMovingReport = (params: Record<string, any>) => defHttp.get<any[]>({ url: '/supermarket/report/slow-moving', params });
export const getGrossProfitReport = (params: Record<string, any>) => defHttp.get<any[]>({ url: '/supermarket/report/gross-profit', params });
export const getInventoryLedgerReport = (params: Record<string, any>) => defHttp.get<PageResult>({ url: '/supermarket/report/ledger', params });
export const reportExportUrl = (type: string) => `/supermarket/report/export/${type}`;
