<template>
  <PageWrapper :title="title">
    <a-card :bordered="false">
      <a-form layout="inline" :model="query" class="search-form">
        <a-form-item v-for="field in searchFields" :key="field.name" :label="field.label">
          <a-select v-if="field.type === 'select'" v-model:value="query[field.name]" :options="optionsFor(field)" allow-clear :placeholder="`请选择${field.label}`" style="width:180px" />
          <a-input v-else v-model:value="query[field.name]" allow-clear :placeholder="`请输入${field.label}`" @pressEnter="load" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="load">查询</a-button>
          <a-button class="ml-2" @click="resetQuery">重置</a-button>
        </a-form-item>
      </a-form>
      <a-button v-auth="`supermarket:${kind}:add`" type="primary" class="mb-3" @click="openCreate">新增{{ title }}</a-button>
      <a-table row-key="id" :columns="columns" :data-source="rows" :loading="loading" :pagination="pagination" @change="onTableChange">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'"><a-tag :color="record.status === 1 ? 'green' : 'default'">{{ record.status === 1 ? '启用' : '停用' }}</a-tag></template>
          <template v-else-if="column.key === 'action'">
            <a-button v-auth="`supermarket:${kind}:edit`" type="link" size="small" @click="openEdit(record)">编辑</a-button>
            <a-popconfirm title="确定删除？若资料已被业务使用，系统将拒绝删除，请改为停用。" @confirm="remove(record.id)">
              <a-button v-auth="`supermarket:${kind}:delete`" type="link" danger size="small">删除</a-button>
            </a-popconfirm>
          </template>
        </template>
      </a-table>
    </a-card>
    <a-modal v-model:open="visible" :title="`${editing ? '编辑' : '新增'}${title}`" :confirm-loading="saving" width="720px" @ok="submit">
      <a-form ref="formRef" :model="form" :rules="rules" :label-col="{ span: 6 }" :wrapper-col="{ span: 17 }">
        <a-row :gutter="16">
          <a-col v-for="field in formFields" :key="field.name" :span="field.span || 12">
            <a-form-item :name="field.name" :label="field.label">
              <a-select v-if="field.type === 'select'" v-model:value="form[field.name]" :options="optionsFor(field)" :disabled="field.disabled" allow-clear />
              <a-input-number v-else-if="field.type === 'number'" v-model:value="form[field.name]" :min="field.min" :precision="field.precision" :disabled="field.disabled" class="w-full" />
              <a-date-picker v-else-if="field.type === 'date'" v-model:value="form[field.name]" value-format="YYYY-MM-DD" :disabled="field.disabled" class="w-full" />
              <a-textarea v-else-if="field.type === 'textarea'" v-model:value="form[field.name]" :rows="2" :disabled="field.disabled" />
              <a-input v-else v-model:value="form[field.name]" :maxlength="field.maxlength" :placeholder="field.placeholder" :disabled="field.disabled" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </PageWrapper>
</template>
<script lang="ts" setup>
  import { computed, onMounted, reactive, ref } from 'vue';
  import { message } from 'ant-design-vue';
  import { PageWrapper } from '/@/components/Page';
  import { deleteMasterData, listEnabledMasterData, listMasterData, MasterDataKind, saveMasterData } from '/@/api/supermarket';
  interface Field { name: string; label: string; type?: string; required?: boolean; disabled?: boolean; placeholder?: string; min?: number; precision?: number; maxlength?: number; span?: number; options?: any[]; source?: MasterDataKind; }
  const props = defineProps<{ kind: MasterDataKind; title: string; columns: any[]; formFields: Field[]; searchFields: Field[] }>();
  const rows = ref<any[]>([]), loading = ref(false), visible = ref(false), saving = ref(false), editing = ref(false), formRef = ref();
  const query = reactive<Record<string, any>>({}), form = reactive<Record<string, any>>({}), optionMap = reactive<Record<string, any[]>>({});
  const pagination = reactive({ current: 1, pageSize: 10, total: 0, showSizeChanger: true });
  const columns = computed(() => [...props.columns, { title: '状态', key: 'status', dataIndex: 'status', width: 80 }, { title: '操作', key: 'action', fixed: 'right', width: 130 }]);
  const rules = computed(() => Object.fromEntries(props.formFields.filter((f) => f.required).map((f) => [f.name, [{ required: true, message: `请输入${f.label}` }]])));
  async function load() { loading.value = true; try { const data = await listMasterData(props.kind, { ...query, pageNo: pagination.current, pageSize: pagination.pageSize }); rows.value = data.records; pagination.total = data.total; } finally { loading.value = false; } }
  function resetQuery() { Object.keys(query).forEach((k) => delete query[k]); pagination.current = 1; load(); }
  function defaults() { Object.keys(form).forEach((k) => delete form[k]); form.status = 1; if (props.kind === 'product') Object.assign(form, { purchasePrice: 0, salePrice: 0, warningStock: 0 }); if (props.kind === 'category') form.sortNo = 0; if (props.kind === 'supplier') form.creditDays = 0; if (props.kind === 'member') Object.assign(form, { gender: 0, balance: 0, points: 0, totalConsumption: 0 }); }
  function openCreate() { editing.value = false; defaults(); visible.value = true; }
  function openEdit(record: any) { editing.value = true; defaults(); Object.assign(form, record); visible.value = true; }
  async function submit() { await formRef.value.validate(); saving.value = true; try { await saveMasterData(props.kind, { ...form }); message.success('保存成功'); visible.value = false; load(); } finally { saving.value = false; } }
  async function remove(id: string) { await deleteMasterData(props.kind, id); message.success('删除成功'); load(); }
  function onTableChange(p: any) { pagination.current = p.current; pagination.pageSize = p.pageSize; load(); }
  function optionsFor(field: Field) { return field.source ? optionMap[field.source] || [] : field.options || []; }
  onMounted(async () => { const sources = [...new Set([...props.formFields, ...props.searchFields].map((f) => f.source).filter(Boolean))] as MasterDataKind[]; await Promise.all(sources.map(async (source) => { const data:any[] = await listEnabledMasterData(source); optionMap[source] = data.map((v) => ({ label: v.categoryName || v.supplierName || v.productName || v.memberName, value: v.id })); })); load(); });
</script>
<style scoped>.search-form{margin-bottom:16px}.w-full{width:100%}.ml-2{margin-left:8px}.mb-3{margin-bottom:12px}</style>
