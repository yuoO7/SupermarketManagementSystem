<template>
  <PageWrapper :title="title" :content="description">
    <Alert
      type="info"
      show-icon
      message="模块骨架已就绪"
      description="当前页面是任务 1 的占位入口，具体业务功能将在后续任务中实现。"
    />
  </PageWrapper>
</template>

<script lang="ts" setup>
  import { Alert } from 'ant-design-vue';
  import { PageWrapper } from '/@/components/Page';

  defineProps<{
    title: string;
    description: string;
  }>();
</script>
