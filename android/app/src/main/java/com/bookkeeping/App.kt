package com.bookkeeping

import android.app.Application
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import com.bookkeeping.data.local.entity.BookEntity
import com.bookkeeping.data.local.entity.CategoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.bookkeeping.remind.DailyRemindWorker
import com.bookkeeping.remind.RecurringWorker
import com.bookkeeping.service.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.init(this)
        NotificationHelper.showQuickPanel()
        DailyRemindWorker.schedule(this)
        RecurringWorker.schedule(this)
        seedDefaultData()
    }

    private fun seedDefaultData() {
        val db = AppDatabase.getInstance(this)
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val existingAccounts = db.accountDao().getAll().first()
                if (existingAccounts.isEmpty()) {
                    db.accountDao().insert(AccountEntity(name = "微信", icon = "💬", type = "wechat", sortOrder = 0))
                    db.accountDao().insert(AccountEntity(name = "支付宝", icon = "🔵", type = "alipay", sortOrder = 1))
                    db.accountDao().insert(AccountEntity(name = "银行卡", icon = "🏦", type = "bank", sortOrder = 2))
                    db.accountDao().insert(AccountEntity(name = "现金", icon = "💵", type = "cash", sortOrder = 3))
                }
            } catch (_: Exception) {}
            try {
                val cats = listOf(
                        CategoryEntity(1, "餐饮", "🍔", "[\"饭\",\"面\",\"粉\",\"粥\",\"汤\",\"菜\",\"米线\",\"火锅\",\"烧烤\",\"小吃\",\"奶茶\",\"咖啡\",\"饮料\",\"快餐\",\"外卖\",\"食堂\",\"餐厅\",\"麦当劳\",\"肯德基\",\"必胜客\",\"星巴克\",\"瑞幸\",\"喜茶\",\"奈雪\",\"汉堡\",\"炸鸡\",\"麻辣烫\",\"冒菜\",\"串串\",\"大排档\",\"沙县\",\"兰州拉面\",\"黄焖鸡\",\"螺蛳粉\",\"饺子\",\"馄饨\",\"包子\",\"煎饼\",\"面包\",\"蛋糕\",\"甜品\",\"水果\",\"零食\",\"超市\",\"便利店\",\"美团\",\"饿了么\",\"盒马\",\"山姆\",\"买菜\",\"食堂\",\"食档\"]", true, 1),
                        CategoryEntity(2, "交通", "🚇", "[\"滴滴\",\"打车\",\"出租车\",\"地铁\",\"公交\",\"高铁\",\"火车\",\"飞机\",\"加油\",\"充电\",\"停车\",\"高速\",\"共享单车\",\"哈啰\",\"美团单车\",\"青桔\",\"骑行\",\"曹操\",\"T3\",\"顺风车\",\"火车票\",\"机票\",\"ETC\",\"洗车\"]", true, 2),
                        CategoryEntity(3, "购物", "🛒", "[\"淘宝\",\"天猫\",\"京东\",\"拼多多\",\"苏宁\",\"唯品会\",\"闲鱼\",\"得物\",\"山姆\",\"盒马\",\"沃尔玛\",\"永辉\",\"大润发\",\"便利店\",\"商场\",\"网购\",\"屈臣氏\",\"名创优品\",\"无印良品\",\"代购\",\"海淘\"]", true, 3),
                        CategoryEntity(4, "娱乐", "🎮", "[\"电影\",\"游戏\",\"KTV\",\"唱歌\",\"旅游\",\"景点\",\"门票\",\"演唱会\",\"酒吧\",\"网吧\",\"steam\",\"epic\",\"暴雪\",\"任天堂\",\"switch\",\"ps5\",\"playstation\",\"xbox\",\"王者荣耀\",\"原神\",\"和平精英\",\"游戏充值\",\"网费\",\"棋牌\",\"麻将\",\"台球\",\"密室\",\"剧本杀\",\"游乐园\",\"迪士尼\",\"环球影城\",\"酒店\",\"民宿\",\"露营\"]", true, 4),
                        CategoryEntity(5, "居住", "🏠", "[\"房租\",\"房贷\",\"水电\",\"水费\",\"电费\",\"煤气\",\"燃气\",\"物业\",\"宽带\",\"网费\",\"维修\",\"装修\",\"暖气\",\"清洁\",\"搬家\",\"快递\",\"中介\",\"房产\"]", true, 5),
                        CategoryEntity(6, "医疗", "💊", "[\"医院\",\"药\",\"诊所\",\"体检\",\"挂号\",\"住院\",\"急诊\",\"牙科\",\"眼科\",\"医保\",\"检查\",\"手术\",\"中药\",\"西药\",\"药店\",\"感冒\",\"康复\",\"理疗\"]", true, 6),
                        CategoryEntity(7, "教育", "📚", "[\"书\",\"课程\",\"培训\",\"考试\",\"学费\",\"学习\",\"考研\",\"考公\",\"雅思\",\"托福\",\"教材\",\"网课\",\"付费\",\"得到\",\"知乎\",\"知识星球\",\"极客时间\",\"慕课\",\"图书馆\"]", true, 7),
                        CategoryEntity(8, "服装", "👗", "[\"衣\",\"鞋\",\"裤\",\"帽\",\"袜\",\"包\",\"饰品\",\"眼镜\",\"优衣库\",\"ZARA\",\"HM\",\"UR\",\"耐克\",\"阿迪\",\"安踏\",\"李宁\",\"匡威\",\"vans\",\"手表\",\"珠宝\",\"首饰\",\"运动\",\"跑步鞋\",\"板鞋\"]", true, 8),
                        CategoryEntity(9, "日用", "🧴", "[\"牙膏\",\"洗发\",\"沐浴\",\"纸巾\",\"洗衣\",\"清洁\",\"日用品\",\"洗衣液\",\"洗洁精\",\"毛巾\",\"垃圾袋\",\"电池\",\"灯泡\",\"拖把\",\"保鲜膜\",\"收纳\",\"五金\",\"工具\",\"厨具\",\"碗\",\"筷子\",\"杯子\"]", true, 9),
                        CategoryEntity(10, "通讯", "📱", "[\"话费\",\"流量\",\"手机\",\"宽带\",\"中国移动\",\"中国联通\",\"中国电信\",\"话费充值\",\"流量包\",\"话费缴纳\"]", true, 10),
                        CategoryEntity(11, "转账", "💸", "[\"转账\",\"红包\",\"汇款\",\"AA\",\"群收款\",\"提现\",\"零钱\",\"退款\",\"返现\"]", true, 11),
                        CategoryEntity(12, "其他", "📦", "[]", true, 12),
                    )
                db.categoryDao().insertAll(cats)
            } catch (_: Exception) {}
            try {
                val defaultBook = db.bookDao().getDefault()
                if (defaultBook == null) {
                    db.bookDao().insert(BookEntity(name = "日常", icon = "📒", isDefault = true, sortOrder = 0))
                }
            } catch (_: Exception) {}
        }
    }
}
