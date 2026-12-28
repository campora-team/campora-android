package cn.campora.app.school.bupt

import cn.campora.app.school.api.*
import cn.campora.app.school.api.ServiceGroup.LEARNING
import cn.campora.app.school.api.ServiceGroup.LIFE
import cn.campora.app.school.api.ServiceKind.ACADEMIC
import cn.campora.app.school.api.ServiceKind.IDENTITY

internal const val NOTICE_PAGE = "school_web/notices"
internal const val ASSIGNMENT_PAGE = "school_web/ucloud"
internal const val ACADEMIC_SITE = "https://jwgl.bupt.edu.cn/"
internal const val LEARNING_SITE = "https://ucloud.bupt.edu.cn/"

internal val buptServices = SchoolServices(
    platform = "教学云",
    attachmentHint = "在教学云、校园通知或作业中点击附件即可直接下载",
    campusExample = "如：西土城 / 沙河",
    noticesRoute = NOTICE_PAGE,
    assignmentRoute = ASSIGNMENT_PAGE,
    webRoutes = mapOf(NOTICE_PAGE to "北邮校园通知", ASSIGNMENT_PAGE to "教学云作业"),
    entries = listOf(
        SchoolService("schedule", "课程表", LEARNING, ACADEMIC, "课表", "每日课表与课程详情"),
        SchoolService("assignments", "作业", LEARNING, IDENTITY, "学校作业 待办", "待交作业与截止提醒"),
        SchoolService("exams", "考试", LEARNING, ACADEMIC, "考试安排", "考试时间与考场安排"),
        SchoolService("rooms", "空教室", LEARNING, ACADEMIC, "空闲教室 自习 教室", "按教学楼查询空闲教室", requiresCampus = true, allowsSavedAcademicLogin = true),
        SchoolService("grades", "成绩查询", LEARNING, ACADEMIC, "绩点 GPA", "各学期成绩与绩点明细"),
        SchoolService("bus", "班车", LIFE, keywords = "校际班车 校车 交通", subtitle = "校际班车发车时刻", requiresCampus = true),
        SchoolService("electricity", "宿舍电费", LIFE, keywords = "沙河 公寓 余额 电表 充值", subtitle = "沙河公寓余额与用电趋势"),
        SchoolService("map", "校园地图", LIFE, keywords = "校区 地点", subtitle = "校区建筑与常用地点", requiresCampus = true),
        SchoolService("notices", "官网通知", LIFE, keywords = "公告 校园通知 官网", subtitle = "免密直达与公告"),
        SchoolService("official_academic", "本科教务系统", LEARNING, keywords = "教务", shortTitle = "教务系统", externalUrl = ACADEMIC_SITE),
        SchoolService("official_cloud", "教学云", LEARNING, keywords = "学习平台", externalUrl = LEARNING_SITE, systemBrowser = true),
        SchoolService("library", "图书馆预约", LIFE, keywords = "图书馆", shortTitle = "图书馆", externalUrl = "https://lib.bupt.edu.cn/"),
        SchoolService("dining", "后勤与餐饮", LIFE, keywords = "食堂 后勤", shortTitle = "后勤餐饮", externalUrl = "https://hq.bupt.edu.cn/")
    ),
    dailyOrder = listOf("schedule", "assignments", "exams", "rooms", "bus", "grades", "electricity", "map")
)
