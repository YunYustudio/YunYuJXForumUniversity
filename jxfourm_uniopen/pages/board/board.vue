<template>
  <view class="page">
    <!-- L1 顶栏 -->
    <view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="top-bar">
        <view class="back" @click="onBack">
          <image class="back-ic" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
        </view>
        <view class="nav-title">板块</view>
        <view class="capsule-holder"></view>
      </view>
    </view>

    <!-- 主体 -->
    <scroll-view class="body" scroll-y>
      <view class="overview">{{ overview }}</view>

      <view class="board-grid">
        <view
          v-for="b in boards"
          :key="b.id"
          class="board-card"
          @click="onBoard(b)"
        >
          <view class="icon-area">
            <image class="board-ic" :src="iconSrc(b.icon)" mode="aspectFit" />
          </view>
          <text class="board-title">{{ b.name }}</text>
        </view>
      </view>

      <view v-if="loading && boards.length === 0" class="state">加载中…</view>
      <view v-else-if="error" class="state" @click="loadBoards">加载失败，点击重试</view>
      <view v-else-if="boards.length === 0" class="state">暂无板块</view>

      <view class="bottom-gap"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import iconfontIcons from '@/utils/iconfont-icons.js'
import { fetchBoards } from '@/api/board'

const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

const boards = ref([])
const loading = ref(false)
const error = ref(false)

async function loadBoards() {
  if (loading.value) return
  loading.value = true
  error.value = false
  try {
    const list = await fetchBoards()
    boards.value = (list || []).map((b) => ({
      id: b.id,
      name: b.title,
      icon: b.icon
    }))
  } catch (e) {
    error.value = true
  } finally {
    loading.value = false
  }
}

const overview = ref('')

function syncDerived() {
  overview.value = boards.value.length + ' 个板块'
}

const iconSrc = (icon) => {
  if (!icon) return ''
  if (/^(https?:|data:|\/)/.test(icon)) return icon
  if (/\.svg$/i.test(icon)) return '/static/board/' + icon
  return iconfontIcons['icon-board-' + icon] || ''
}

const onBack = () => {
  uni.navigateBack({
    delta: 1,
    fail: () => uni.switchTab({ url: '/pages/mine/mine' })
  })
}

// 进入板块帖子列表页（设计文档《商业化板块页面标准展示文档设计》§3 L3 跳转契约：
// navigateTo /pages/board-posts/board-posts?boardId=&title=，500ms 防连点锁）
let navigating = false
function onBoard(b) {
  if (navigating) return
  navigating = true
  uni.navigateTo({
    url: '/pages/board-posts/board-posts?boardId=' + b.id + '&title=' + encodeURIComponent(b.name),
    complete: () => {
      setTimeout(() => {
        navigating = false
      }, 500)
    }
  })
}

onMounted(async () => {
  await loadBoards()
  syncDerived()
})
</script>

<style lang="scss">
.page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: $jx-color-page-bg;
}

.nav {
  flex-shrink: 0;
  background-color: $jx-color-page-bg;
}
.top-bar {
  display: flex;
  flex-direction: row;
  align-items: center;
  height: $jx-size-nav;
  padding: 0 $jx-space-lg;
  gap: $jx-space-base;
}
.back {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  flex-shrink: 0;
  background-color: $jx-color-card-bg;
  border: 1rpx solid rgba(31, 41, 55, 0.12);
  border-radius: 50%;
  box-shadow: 0 2rpx 8rpx rgba(31, 41, 55, 0.08);
}
.back:active {
  background-color: rgba(43, 122, 143, 0.1);
}
.back-ic {
  width: 36rpx;
  height: 36rpx;
}
.nav-title {
  flex: 1;
  text-align: center;
  color: $jx-color-title;
  font-size: $jx-fs-act-title;
  font-weight: 700;
}
.capsule-holder {
  width: $jx-size-capsule-w;
  height: $jx-size-capsule-h;
}

.body {
  flex: 1;
  overflow-y: auto;
}

.overview {
  padding: $jx-space-base $jx-space-lg;
  color: $jx-color-body;
  font-size: $jx-fs-overview;
}

.board-grid {
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  padding: 0 $jx-space-lg;
  gap: $jx-space-base;
}
.board-card {
  display: flex;
  flex-direction: row;
  align-items: center;
  width: calc((100% - #{$jx-space-base}) / 2);
  max-width: calc((100% - #{$jx-space-base}) / 2);
  height: $jx-size-board-card-h;
  min-width: 0;
  flex: 0 0 calc((100% - #{$jx-space-base}) / 2);
  padding: $jx-space-card;
  gap: $jx-space-14;
  overflow: hidden;
  background-color: $jx-color-card-bg;
  border-radius: $jx-radius-24;
  box-shadow: $jx-shadow-card;
}
.board-card:active {
  background-color: $jx-color-primary-bg;
}
.icon-area {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: $jx-size-board-icon;
  height: $jx-size-board-icon;
  background-color: $jx-color-page-bg;
  border-radius: $jx-radius-14;
}
.board-ic {
  width: $jx-size-icon-32;
  height: $jx-size-icon-32;
}
.board-title {
  display: block;
  flex: 1;
  min-width: 0;
  width: 100%;
  color: $jx-color-title;
  font-size: $jx-fs-subtitle;
  font-weight: 700;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.bottom-gap {
  height: calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
}
.state {
  text-align: center;
  color: $jx-color-aux;
  font-size: $jx-fs-aux;
  padding: $jx-space-lg 0;
}
</style>
