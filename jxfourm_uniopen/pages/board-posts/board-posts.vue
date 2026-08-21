<template>
  <view class="page">
    <!-- L1 顶栏（自绘：返回 + 板块标题，对齐 board.vue 结构） -->
    <view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="top-bar">
        <view class="back" @click="onBack">
          <image class="back-ic" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
        </view>
        <view class="nav-title">{{ title }}</view>
        <view class="capsule-holder"></view>
      </view>
    </view>

    <!-- 帖子流 -->
    <view class="post-list">
      <post-card
        v-for="p in posts"
        :key="p.id"
        :post="p"
        @click="onOpenPost"
        @like="onPostLike"
        @comment="onPostComment"
        @favorite="onPostFavorite"
        @more="onPostMore"
      />
    </view>

    <!-- 状态：加载中 / 错误 / 空 / 没有更多 -->
    <view v-if="loading && posts.length === 0" class="state">
      <text class="state-text">加载中…</text>
    </view>
    <view v-else-if="error" class="state" @click="reload">
      <text class="state-text">加载失败，点击重试</text>
    </view>
    <view v-else-if="!loading && posts.length === 0" class="state">
      <text class="state-text">该板块暂无帖子，快来发布第一篇吧</text>
    </view>
    <view v-else-if="loading" class="state">
      <text class="state-text">加载中…</text>
    </view>
    <view v-else-if="!hasMore" class="state">
      <text class="state-text">没有更多了</text>
    </view>

    <view class="bottom-gap"></view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import iconfontIcons from '@/utils/iconfont-icons.js'
import { fetchFeed } from '@/api/feed'
import { likePost, unlikePost, favoritePost, unfavoritePost } from '@/api/post'
import { fromNow } from '@/utils/format'
import { requireLogin } from '@/utils/login-guard'

const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

// 路由参数：boardId + 板块标题（设计文档 §3 跳转契约 board-posts?boardId=&title=）
const boardId = ref(null)
const title = ref('板块')

onLoad((options) => {
  boardId.value = options.boardId || null
  let t = options.title || ''
  try {
    t = decodeURIComponent(t)
  } catch (e) {
    // 微信对 URL 参数可能已解码，解码失败则原样使用
  }
  if (t) title.value = t
})

// 帖子流（复用首页同款：fetchFeed({ boardId }) 按板块拉流，游客可访问）
const posts = ref([])
const loading = ref(false)
const error = ref(false)
const page = ref(1)
const hasMore = ref(true)
const PAGE_SIZE = 20

function mapPost(p) {
  return {
    id: p.id,
    author: p.author ? p.author.nickname : '匿名',
    avatar: p.author ? p.author.avatar : '',
    anonymous: false,
    time: fromNow(p.createdAt),
    title: p.title,
    body: p.summary || '',
    images: p.images || [],
    // 板块内帖子统一打当前板块标签
    tag: title.value,
    liked: !!p.liked,
    favorited: !!p.favorited,
    likeCount: p.likeCount || 0,
    commentCount: p.commentCount || 0
  }
}

async function load(reset) {
  if (!boardId.value) return
  if (reset) {
    page.value = 1
    hasMore.value = true
  }
  if (loading.value) return
  loading.value = true
  error.value = false
  try {
    const res = await fetchFeed({
      boardId: boardId.value,
      page: page.value,
      size: PAGE_SIZE
    })
    const list = (res && res.list) || []
    const mapped = list.map(mapPost)
    if (reset) posts.value = mapped
    else posts.value = posts.value.concat(mapped)
    hasMore.value = !!(res && res.hasMore)
    if (hasMore.value) page.value += 1
  } catch (e) {
    error.value = true
  } finally {
    loading.value = false
  }
}

function reload() {
  load(true)
}

// 触底加载更多
onReachBottom(() => {
  if (!loading.value && hasMore.value) load(false)
})
// 下拉刷新
onPullDownRefresh(async () => {
  try {
    await load(true)
  } finally {
    uni.stopPullDownRefresh()
  }
})

function onOpenPost(p) {
  uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
}
function onPostComment(p) {
  if (!requireLogin('发表评论')) return
  uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
}
function onPostMore(p) {
  uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
}
async function onPostLike(p) {
  if (!requireLogin('点赞帖子')) return
  const willLike = !p.liked
  p.liked = willLike
  p.likeCount += willLike ? 1 : -1
  try {
    if (willLike) await likePost(p.id)
    else await unlikePost(p.id)
  } catch (e) {
    p.liked = !willLike
    p.likeCount += willLike ? -1 : 1
  }
}
async function onPostFavorite(p) {
  if (!requireLogin('收藏帖子')) return
  const willFav = !p.favorited
  p.favorited = willFav
  try {
    if (willFav) await favoritePost(p.id)
    else await unfavoritePost(p.id)
  } catch (e) {
    p.favorited = !willFav
  }
}

const onBack = () => {
  uni.navigateBack({
    delta: 1,
    fail: () => uni.switchTab({ url: '/pages/index/index' })
  })
}

onMounted(() => {
  load(true)
})
</script>

<style lang="scss">
.page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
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
  border: 1rpx solid $jx-color-hairline;
  border-radius: 50%;
  box-shadow: $jx-shadow-card;
}
.back:active {
  background-color: $jx-color-primary-bg;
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
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.capsule-holder {
  width: $jx-size-capsule-w;
  height: $jx-size-capsule-h;
}

.post-list {
  display: flex;
  flex-direction: column;
  gap: $jx-space-base;
  padding: $jx-space-base $jx-space-lg 0;
}

.state {
  padding: $jx-space-lg 0;
  display: flex;
  justify-content: center;
}
.state-text {
  font-size: $jx-fs-body;
  color: $jx-color-aux;
}

.bottom-gap {
  height: calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
}
</style>
