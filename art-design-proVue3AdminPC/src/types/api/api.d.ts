/**
 * API 接口类型定义模块
 *
 * 提供 JX 蕴宇高校论坛后台管理端全部接口的类型定义
 *
 * ## 主要功能
 *
 * - 通用类型（分页参数、响应结构等）
 * - 认证类型（管理员登录、身份、改密）
 * - 论坛管理类型（用户/帖子/评论/举报/板块/内容过滤）
 * - 跑腿管理类型（订单/评价/跑腿员认证）
 * - 学校管理类型（学校/校区/院系/专业）
 * - 运营管理类型（优惠券/活动/校园指南/公告/推送）
 * - 系统管理类型（管理员/角色/操作日志/系统配置）
 *
 * ## 使用方式
 *
 * ```typescript
 * const params: Api.Auth.LoginParams = { username: 'admin', password: '123456' }
 * const response: Api.Auth.LoginResult = await fetchAdminLogin(params)
 * ```
 *
 * @module types/api/api
 */

declare namespace Api {
  /** 通用类型 */
  namespace Common {
    /** 分页参数 */
    interface PaginationParams {
      /** 当前页码 */
      current: number
      /** 每页条数 */
      size: number
      /** 总条数 */
      total: number
    }

    /** 通用搜索参数 */
    type CommonSearchParams = Pick<PaginationParams, 'current' | 'size'>

    /** 分页响应基础结构 */
    interface PaginatedResponse<T = any> {
      records: T[]
      current: number
      size: number
      total: number
    }

    /** JX 后端分页响应结构 */
    interface JxPageResult<T = any> {
      list: T[]
      total: number
      hasMore: boolean
    }

    /** 启用状态 */
    type EnableStatus = '1' | '2'
  }

  /** 认证类型 */
  namespace Auth {
    /** 管理员登录参数 */
    interface LoginParams {
      username: string
      password: string
    }

    /** 管理员信息 */
    interface AdminUser {
      id: number
      username: string
      displayName: string
      roleId: number
      roleKey: string
      roleName: string
      status: string
      mustChangePassword: boolean
      lastLoginAt: number
      createdAt: number
    }

    /** 登录响应 */
    interface LoginResult {
      token: string
      expireAt: number
      admin: AdminUser
      roleKey: string
      permissions: string[]
      mustChangePassword: boolean
    }

    /** 修改密码参数 */
    interface ChangePasswordParams {
      oldPassword: string
      newPassword: string
    }

    /** 用户信息（登录后存储） */
    interface UserInfo {
      userId: number
      userName: string
      displayName: string
      roles: string[]
      permissions: string[]
      /** 按钮级权限（模板前端权限模式使用，JX 后端未下发时为空） */
      buttons?: string[]
      /** 邮箱（模板用户菜单展示使用，JX 后端未下发时为空） */
      email?: string
      avatar?: string
    }
  }

  /** 论坛用户管理 */
  namespace ForumUser {
    /** 论坛用户 */
    interface UserItem {
      userId: number
      nickname: string
      avatar: string
      phoneMasked: string
      role: string
      status: string
      schoolId: number
      campusId: number
      studentId: string
      lastLoginAt: number
      createdAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      keyword?: string
      /** 昵称 模糊匹配 */
      nickname?: string
      /** 手机号 模糊匹配 */
      phone?: string
      /** 学号 模糊匹配 */
      studentId?: string
      /** 用户 ID 精确筛选 */
      userId?: number
      status?: string
      schoolId?: number
      campusId?: number
    }

    /** 变更角色参数 */
    interface RoleParams {
      role: string
    }

    /** 新增论坛用户参数（后台手动建档） */
    interface CreateParams {
      nickname: string
      avatar?: string
      phone?: string
      gender?: string
      role?: string
      status?: string
      schoolId?: number
      campusId?: number
      collegeId?: number
      majorId?: number
      studentId?: string
      className?: string
      education?: string
      enrollYear?: string
      grade?: string
      bio?: string
    }

    /** 编辑论坛用户资料参数（全部可选，只更新传入的非 null 字段） */
    interface UpdateParams {
      nickname?: string
      avatar?: string
      gender?: string
      phone?: string
      schoolId?: number
      campusId?: number
      collegeId?: number
      majorId?: number
      studentId?: string
      className?: string
      education?: string
      enrollYear?: string
      grade?: string
      bio?: string
    }

    /** 变更状态参数 */
    interface StatusParams {
      status: string
      /** 操作原因（封禁/禁用留痕） */
      reason?: string
    }
  }

  /** 帖子管理 */
  namespace Post {
    /** 帖子 */
    interface Item {
      id: number
      title: string
      content: string
      authorId: number
      author: UserBrief
      boardId: number
      schoolId: number
      campusId: number
      status: string
      auditStatus: string
      auditDetail: string
      likeCount: number
      commentCount: number
      viewCount: number
      pinned: number
      featured: number
      trending: number
      wecomPushed: number
      moderatedBy: number
      moderationReason: string
      moderatedAt: number
      createdAt: number
    }

    /** 用户摘要 */
    interface UserBrief {
      userId: number
      nickname: string
      avatar: string
      gender: string
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      /** 帖子 ID 精确筛选（下拉选帖子后按 ID 查询） */
      id?: number
      keyword?: string
      status?: string
      auditStatus?: string
      boardId?: number
      schoolId?: number
      campusId?: number
      authorId?: number
    }

    /** 审核状态参数 */
    interface StatusParams {
      status: string
      reason?: string
    }

    /** 运营标记参数 */
    interface FlagParams {
      pinned?: number
      featured?: number
      trending?: number
    }

    /** 打回参数 */
    interface RejectParams {
      reason: string
    }
  }

  /** 评论管理 */
  namespace Comment {
    /** 评论 */
    interface Item {
      id: number
      postId: number
      parentId: number
      rootId: number
      authorId: number
      author: Post.UserBrief
      content: string
      likeCount: number
      status: string
      auditStatus: string
      moderatedBy: number
      moderationReason: string
      createdAt: number
      updatedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      /** 评论 ID 精确筛选（下拉选评论后按 ID 查询） */
      id?: number
      keyword?: string
      postId?: number
      authorId?: number
      status?: string
      auditStatus?: string
    }

    /** 删除参数 */
    interface DeleteParams {
      reason?: string
    }
  }

  /** 举报管理 */
  namespace Report {
    /** 举报 */
    interface Item {
      id: number
      reporterId: number
      reporter: Post.UserBrief
      targetType: string
      targetId: number
      reason: string
      description: string
      status: string
      handledBy: number
      handledAt: number
      handleNote: string
      createdAt: number
      targetSummary: string
      targetAuthorId: number
      targetRemoved: boolean
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      status?: string
      targetType?: string
      targetId?: number
      reporterId?: number
      reason?: string
    }

    /** 处理参数 */
    interface HandleParams {
      status: string
      handleNote?: string
    }
  }

  /** 跑腿订单管理 */
  namespace Errand {
    /** 订单 */
    interface Item {
      id: number
      orderNo: string
      title: string
      type: string
      priceFen: number
      commissionFen: number
      totalPayFen: number
      pickup: string
      delivery: string
      detail: string
      schoolId: number
      campusId: number
      publisherId: number
      publisher: Post.UserBrief
      runnerId: number
      runner: Post.UserBrief
      status: string
      cancelReason: string
      createdAt: number
      deadlineAt: number
      paidAt: number
      acceptedAt: number
      deliveredAt: number
      confirmedAt: number
      finishRemark: string
      finishImages: string
      rating: number
      reviewContent: string
      reviewedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      /** 订单 ID 精确筛选 */
      id?: number
      status?: string
      paymentStatus?: string
      schoolId?: number
      campusId?: number
      publisherId?: number
      runnerId?: number
      keyword?: string
    }

    /** 取消订单参数 */
    interface CancelParams {
      reason?: string
    }
  }

  /** 跑腿评价管理 */
  namespace ErrandReview {
    /** 评价 */
    interface Item {
      id: number
      orderId: number
      publisherId: number
      publisher: Post.UserBrief
      runnerId: number
      runner: Post.UserBrief
      overallRating: number
      speedRating: number
      attitudeRating: number
      integrityRating: number
      content: string
      images: string
      anonymous: boolean
      runnerReply: string
      runnerRepliedAt: number
      auditStatus: string
      createdAt: number
      updatedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      /** 评价 ID 精确筛选 */
      id?: number
      orderId?: number
      publisherId?: number
      runnerId?: number
      auditStatus?: string
      keyword?: string
    }
  }

  /** 跑腿员认证管理 */
  namespace Runner {
    /** 跑腿员 */
    interface Item {
      userId: number
      nickname: string
      certifyStatus: string
      schoolId: number
      campusId: number
      studentId: string
      realnameStatus: string
      identityName: string
      identityIdLast4: string
      totalOrders: number
      totalCompleted: number
      totalCancelled: number
      rejectReason: string
      certifiedAt: number
      createdAt: number
      updatedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      certifyStatus?: string
      schoolId?: number
      campusId?: number
      keyword?: string
      /** 用户 ID 精确筛选 */
      userId?: number
    }

    /** 审核参数 */
    interface CertifyParams {
      status: string
      rejectReason?: string
    }
  }

  /** 学校校区管理 */
  namespace School {
    /** 学校 */
    interface SchoolItem {
      id: number
      name: string
      code: string
      sort: number
      enabled: number
    }

    /** 校区 */
    interface CampusItem {
      id: number
      schoolId: number
      name: string
      location: string
      latitude: number
      longitude: number
      runnerServiceQr: string
      sort: number
      enabled: number
    }

    /** 院系 */
    interface CollegeItem {
      id: number
      schoolId: number
      name: string
      sort: number
      majors: MajorItem[]
    }

    /** 专业 */
    interface MajorItem {
      id: number
      collegeId: number
      name: string
      sort: number
    }

    /** 学校树节点 */
    interface TreeItem {
      id: number
      name: string
      code: string
      sort: number
      enabled: number
      campuses: CampusItem[]
      colleges: CollegeItem[]
    }

    /** 学校保存参数 */
    interface SchoolSaveParams {
      name: string
      code?: string
      sort?: number
      enabled?: number
    }

    /** 校区保存参数 */
    interface CampusSaveParams {
      schoolId: number
      name: string
      location?: string
      latitude?: number
      longitude?: number
      runnerServiceQr?: string
      sort?: number
      enabled?: number
    }

    /** 院系保存参数 */
    interface CollegeSaveParams {
      schoolId: number
      name: string
      sort?: number
    }

    /** 专业保存参数 */
    interface MajorSaveParams {
      collegeId: number
      name: string
      sort?: number
    }
  }

  /** 板块管理 */
  namespace Board {
    /** 板块 */
    interface Item {
      id: number
      title: string
      description: string
      boardKey: string
      icon: string
      color: string
      cover: string
      sort: number
      enabled: number
    }

    /** 保存参数 */
    interface SaveParams {
      title: string
      description?: string
      boardKey: string
      icon?: string
      color?: string
      cover?: string
      sort?: number
      enabled?: number
    }
  }

  /** 内容过滤规则 */
  namespace ContentFilter {
    /** 规则 */
    interface Item {
      id: number
      name: string
      ruleType: string
      pattern: string
      action: string
      maskText: string
      scope: string
      enabled: number
      hitCount: number
      sortOrder: number
      createdAt: number
      updatedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      keyword?: string
      ruleType?: string
      enabled?: number
    }

    /** 保存参数 */
    interface SaveParams {
      name: string
      ruleType: string
      pattern: string
      action?: string
      maskText?: string
      scope?: string
      enabled?: number
      sortOrder?: number
    }
  }

  /** 优惠券管理 */
  namespace Coupon {
    /** 优惠券模板 */
    interface Item {
      id: number
      name: string
      couponType: string
      discountFen: number
      discountPct: number
      minOrderFen: number
      maxDiscountFen: number
      totalCount: number
      claimedCount: number
      usedCount: number
      perUserLimit: number
      pointsRequired: number
      scope: string
      startTime: number
      endTime: number
      status: string
      description: string
      startTimeText: string
      endTimeText: string
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      status?: string
      couponType?: string
    }

    /** 保存参数 */
    interface SaveParams {
      name: string
      couponType: string
      discountFen?: number
      discountPct?: number
      minOrderFen?: number
      maxDiscountFen?: number
      totalCount?: number
      perUserLimit?: number
      pointsRequired?: number
      scope?: string
      startTime?: number
      endTime?: number
      status?: string
      description?: string
    }
  }

  /** 活动管理 */
  namespace Activity {
    /** 活动 */
    interface Item {
      id: number
      title: string
      subtitle: string
      coverUrl: string
      content: string
      activityType: string
      startTime: number
      endTime: number
      location: string
      maxParticipants: number
      currentParticipants: number
      status: string
      rewardPoints: number
      schoolId: number
      sort: number
      enabled: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      /** 活动 ID 精确筛选 */
      id?: number
      /** 标题/副标题 模糊匹配 */
      keyword?: string
      status?: string
      activityType?: string
      schoolId?: number
    }

    /** 保存参数 */
    interface SaveParams {
      title: string
      subtitle?: string
      coverUrl?: string
      content?: string
      activityType?: string
      startTime?: number
      endTime?: number
      location?: string
      maxParticipants?: number
      status?: string
      rewardPoints?: number
      schoolId?: number
      sort?: number
      enabled?: number
    }
  }

  /** 校园指南管理 */
  namespace Guide {
    /** 指南内容 */
    interface Item {
      id: number
      schoolId: number
      campusId: number
      moduleKey: string
      title: string
      summary: string
      content: string
      coverUrl: string
      images: string
      source: string
      status: string
      sort: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      moduleKey?: string
      schoolId?: number
      status?: string
    }

    /** 保存参数 */
    interface SaveParams {
      schoolId?: number
      campusId?: number
      moduleKey: string
      title?: string
      summary?: string
      content?: string
      coverUrl?: string
      images?: string
      source?: string
      sort?: number
      status?: string
    }
  }

  /** 轮播图管理 */
  namespace Banner {
    /** 轮播图 */
    interface Item {
      id: number
      title: string
      imageUrl: string
      linkUrl: string
      linkType: string
      sort: number
      enabled: boolean
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
    }

    /** 保存参数 */
    interface SaveParams {
      title: string
      imageUrl: string
      linkUrl?: string
      linkType?: string
      sort?: number
      enabled?: boolean
    }
  }

  namespace QrConfig { interface Item { id:number; qrType:string; name:string; schoolId:number|null; campusId:number|null; qrImageUrl:string; description?:string; sort:number; enabled:boolean } interface QueryParams { page:number; size:number; type?:string } interface SaveParams { qrType:string; name:string; schoolId?:number|null; campusId?:number|null; qrImageUrl:string; description?:string; sort?:number; enabled?:boolean } }
  /** 公告管理 */
  namespace Broadcast {
    /** 公告 */
    interface Item {
      id: number
      title: string
      content: string
      enabled: number
      schoolId: number
      campusId: number
      createdAt: number
      updatedAt: number
      createdAtText: string
      updatedAtText: string
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      enabled?: number
    }

    /** 保存参数 */
    interface SaveParams {
      title: string
      content?: string
      enabled?: boolean
      schoolId?: number
      campusId?: number
    }
  }

  /** 角色权限 */
  namespace Role {
    /** 后台权限目录项 */
    interface PermissionOption {
      key: string
      name: string
      groupName: string
      description: string
      scope: 'api' | 'menu' | 'wildcard'
      assignable: boolean
      unknown?: boolean
    }

    /** 角色 */
    interface Item {
      id: number
      roleKey: string
      roleName: string
      description: string
      permissions: string[]
      isSystem: boolean
      status: string
      createdAt: number
      updatedAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      status?: string
    }

    /** 创建参数 */
    interface CreateParams {
      roleKey: string
      roleName: string
      description?: string
      permissions?: string[]
      status?: string
    }

    /** 更新参数 */
    interface UpdateParams {
      roleName?: string
      description?: string
      permissions?: string[]
      status?: string
    }
  }

  /** 管理员管理 */
  namespace AdminUser {
    /** 管理员 */
    interface Item {
      id: number
      username: string
      displayName: string
      roleId: number
      roleKey: string
      roleName: string
      status: string
      mustChangePassword: boolean
      lastLoginAt: number
      createdAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      id?: number
      keyword?: string
      status?: string
    }

    /** 创建参数 */
    interface CreateParams {
      username: string
      password: string
      displayName?: string
      roleId: number
      status?: string
    }

    /** 更新参数 */
    interface UpdateParams {
      displayName?: string
      roleId?: number
      status?: string
      password?: string
    }
  }

  /** 推送管理 */
  namespace Push {
    /** 群绑定 */
    interface BindingItem {
      id: number
      channel: string
      chatId: string
      schoolId: number
      campusId: number
      enabled: boolean
      pushFromAt: number
      createdAt: number
      updatedAt: number
    }

    /** 群绑定保存参数 */
    interface BindingSaveParams {
      channel?: string
      chatId: string
      schoolId?: number
      campusId?: number
      enabled?: boolean
      pushFromAt?: number
    }

    /** 订阅模板 */
    interface TemplateItem {
      id: number
      subType: string
      templateId: string
      title: string
      description: string
      enabled: boolean
      updatedAt: number
    }

    /** 订阅模板保存参数 */
    interface TemplateSaveParams {
      subType: string
      templateId: string
      title?: string
      description?: string
      enabled?: boolean
    }

    /** 推送流水 */
    interface PushLogItem {
      id: number
      channel: string
      status: string
      postId: number
      chatId: string
      title: string
      errorMessage: string
      createdAt: number
    }

    /** 订阅流水 */
    interface SubscribeLogItem {
      id: number
      userId: number
      subType: string
      templateId: string
      sendStatus: string
      errcode: number
      errmsg: string
      sentAt: number
      createdAt: number
    }

    /** 补推参数 */
    interface RetryParams {
      postId: number
      chatId?: string
      force?: boolean
    }
  }

  /** 操作日志 */
  namespace Log {
    /** 日志 */
    interface Item {
      id: number
      module: string
      action: string
      description: string
      targetId: string
      requestMethod: string
      requestPath: string
      requestParams: string
      responseCode: number
      operatorId: number
      operatorName: string
      clientIp: string
      duration: number
      createdAt: number
    }

    /** 查询参数 */
    interface QueryParams {
      page: number
      size: number
      module?: string
      operatorId?: number
    }
  }

  /** 系统配置 */
  namespace Config {
    /** 后台配置回显字段（与 UpdateParams 对齐的非密钥字段） */
    interface ViewParams {
      storageType?: string
      localPath?: string
      cosBucket?: string
      cosRegion?: string
      cosDomain?: string
      /** 是否已配置 COS 密钥（不返回明文） */
      cosSecretConfigured?: boolean
      appId?: string
      appSecretConfigured?: boolean
      payMchId?: string
      payCertId?: string
      payNotifyUrl?: string
      payRefundNotifyUrl?: string
      payPrivateKeyConfigured?: boolean
      payPublicKeyConfigured?: boolean
      payApiV3KeyConfigured?: boolean
      imageCompressEnabled?: boolean
      imageCompressQuality?: number
      errandCommissionEnabled?: boolean
      errandCommissionRate?: number
      errandCouponWaiverEnabled?: boolean
      maintenanceStatus?: boolean
      maintenanceNotice?: string
      /** 小程序品牌名称 */
      brandName?: string
      /** 小程序 Logo 图标地址（图片 URL 或标识） */
      logoUrl?: string
      /** 内容安全：文本检测开关 */
      ugcTextCheckEnabled?: boolean
      /** 内容安全：图片检测开关 */
      ugcImageCheckEnabled?: boolean
    }

    /** 更新参数 */
    interface UpdateParams {
      storageType?: string
      localPath?: string
      cosBucket?: string
      cosRegion?: string
      cosDomain?: string
      cosSecretId?: string
      cosSecretKey?: string
      appId?: string
      appSecret?: string
      payMchId?: string
      payPrivateKey?: string
      payPublicKey?: string
      payCertId?: string
      payApiV3Key?: string
      payNotifyUrl?: string
      payRefundNotifyUrl?: string
      imageCompressEnabled?: boolean
      imageCompressQuality?: number
      errandCommissionEnabled?: boolean
      errandCommissionRate?: number
      errandCouponWaiverEnabled?: boolean
      maintenanceStatus?: boolean
      maintenanceNotice?: string
      /** 小程序品牌名称 */
      brandName?: string
      /** 小程序 Logo 图标地址（图片 URL 或标识） */
      logoUrl?: string
      /** 内容安全：文本检测开关 */
      ugcTextCheckEnabled?: boolean
      /** 内容安全：图片检测开关 */
      ugcImageCheckEnabled?: boolean
    }
  }

  /** 模板演示页类型（系统管理示例） */
  namespace SystemManage {
    /** 用户列表 */
    type UserList = Api.Common.PaginatedResponse<UserListItem>

    /** 用户列表项 */
    interface UserListItem {
      id: number
      avatar: string
      status: string
      userName: string
      userGender: string
      nickName: string
      userPhone: string
      userEmail: string
      userRoles: string[]
      createBy: string
      createTime: string
      updateBy: string
      updateTime: string
    }

    /** 用户搜索参数 */
    type UserSearchParams = Partial<
      Pick<UserListItem, 'id' | 'userName' | 'userGender' | 'userPhone' | 'userEmail' | 'status'> &
        Api.Common.CommonSearchParams
    >

    /** 角色列表 */
    type RoleList = Api.Common.PaginatedResponse<RoleListItem>

    /** 角色列表项 */
    interface RoleListItem {
      roleId: number
      roleName: string
      roleCode: string
      description: string
      enabled: boolean
      createTime: string
    }

    /** 角色搜索参数 */
    type RoleSearchParams = Partial<
      Pick<RoleListItem, 'roleId' | 'roleName' | 'roleCode' | 'description' | 'enabled'> &
        Api.Common.CommonSearchParams & {
          startTime: string | null
          endTime: string | null
        }
    >
  }
}
