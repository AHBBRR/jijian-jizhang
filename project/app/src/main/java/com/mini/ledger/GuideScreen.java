package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 使用教程：一页看完怎么用。 */
public class GuideScreen extends Screen {

    public GuideScreen(MainActivity a) {
        super(a, "使用教程", true);
        installScroll();
        build();
    }

    private void build() {
        LinearLayout intro = Ui.vbox(act);
        intro.setBackground(Theme.round(Theme.card, 18f));
        intro.setElevation(Theme.dpf(1.5f));
        Ui.pad(intro, 20, 18, 20, 18);
        intro.addView(Ui.tvM(act, "30 秒上手", 17f, Theme.text));
        TextView sub = Ui.tv(act, "输入金额 → 点一下分类 → 完事。不需要登录，不需要联网。",
                13f, Theme.text2);
        sub.setLineSpacing(Theme.dpf(5), 1f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(8);
        intro.addView(sub, slp);
        addCard(intro);

        LinearLayout g1 = card("记一笔");
        g1.addView(step(1, "输入金额，支持小数点（最多两位）"));
        g1.addView(step(2, "点任意分类卡片，立刻保存并清空输入框"));
        g1.addView(step(3, "记错了？2 秒内点底部「撤销」即可撤回"));
        g1.addView(tip("「支出 / 收入」在金额上方切换，分类会跟着换"));
        addCard(g1);

        LinearLayout g2 = card("看今天、删记录");
        g2.addView(step(1, "在首页向下滑，拉出「今日明细」"));
        g2.addView(step(2, "单条记录左右滑动，可删除（会再确认一次）"));
        g2.addView(step(3, "点「收起」或点空白处返回记账"));
        addCard(g2);

        LinearLayout g2b = card("补记（当时忘了记）");
        g2b.addView(step(1, "首页右上角的「日历 +」图标，或「今日明细」底部的「补记一笔」"));
        g2b.addView(step(2, "金额、支出 / 收入、分类和平时一样，只是多了一行「日期 / 时间」"));
        g2b.addView(step(3, "点日期、点时间就能改，精确到分钟；不能记未来的账"));
        g2b.addView(tip("保存后还留在本页，点「再记一笔」可以连着补好几笔；补错了 2 秒内点「撤销」"));
        addCard(g2b);

        LinearLayout g3 = card("加备注");
        g3.addView(step(1, "记一笔时：输入金额后长按分类卡片，填备注再保存"));
        g3.addView(step(2, "事后补：点任意一条记录（今日明细、下钻列表、卡流水），就能加备注或改掉原来的"));
        g3.addView(step(3, "备注面板里点「清除备注」可以恢复成没有备注；备注会跟着 CSV 一起导出"));
        g3.addView(tip("没有备注的记录会显示「加备注」提示，点一下就好"));
        addCard(g3);

        LinearLayout g3b = card("分类管理与排序");
        g3b.addView(step(1, "设置 → 分类管理，右上角点「排序」；或者长按任意一个分类直接进入"));
        g3b.addView(step(2, "按住右侧的把手上下拖动，松手就生效，点「完成」退出"));
        g3b.addView(step(3, "支出、收入、卡类型各有各的顺序，首页分类格与补记页网格会跟着变"));
        g3b.addView(step(4, "收入分类可以单独打开「联动预算」：退款 / 报销会回补到预算（「退款」默认已打开）"));
        g3b.addView(tip("设置页的界面顺序、统计里的分类排行仍按金额排，不受这个顺序影响"));
        addCard(g3b);

        LinearLayout g4 = card("福利卡");
        g4.addView(step(1, "「福利卡」页右下角 + 新建，填名称、余额、类型和有效期"));
        g4.addView(step(2, "有效期可选具体到期日，也可以选「长期」；到期前 1 个月卡面会标红「即将过期」"));
        g4.addView(step(3, "点卡片进详情，切「消费扣款 / 充值入账」，输入金额点确认"));
        g4.addView(step(4, "流水录错了：在「交易明细」里左右滑动任意一条，点删除；点一下可改备注"));
        g4.addView(tip("删除后卡内余额会自动改回去，不用再手动充一次；长按卡片可编辑或删除整张卡"));
        g4.addView(tip("想让卡消费算进总支出：设置 → 福利卡计入统计"));
        addCard(g4);

        LinearLayout g5 = card("普通统计");
        g5.addView(step(1, "底部「统计」，默认看本月：总支出 / 总收入 / 结余，附笔数、日均、较上月"));
        g5.addView(step(2, "普通统计固定是本月，没有「月统计 / 年统计」切换，也没有翻月份的箭头"));
        g5.addView(step(3, "「本期预算」可以同时设年预算 / 月预算 / 每 N 天预算，设了哪档显示哪档，蓝条是余量"));
        g5.addView(step(4, "预算的起始日都能改：年预算选几月几日、月预算选每月几号（比如每月 5 日起算），每 N 天选具体从哪天起算"));
        g5.addView(step(5, "再往下是支出构成饼图、每日支出曲线，点分类可下钻到每一笔"));
        g5.addView(tip("退款回补预算时，已用可能变成负数，剩余会显示成 100% 以上"));
        addCard(g5);

        LinearLayout g5b = card("高级统计");
        g5b.addView(step(1, "统计页顶部切到「高级」，下次打开会记住这个选择"));
        g5b.addView(step(2, "「统计区间」点日期自选起止日：再点中间的日期可以先选月、再选年，左右箭头翻页"));
        g5b.addView(step(3, "也可用「近7天 / 近30天 / 本月 / 上月 / 今年」快捷区间，点「重置」回到本月"));
        g5b.addView(step(4, "「支出构成」看这段时间各分类的占比，接着是「区间洞察」：环比、最大单笔、花得最多的一天、周末占比、最常记的分类"));
        g5b.addView(step(5, "再往下是按天 / 按周 / 按月的支出趋势和分类排行，点任意一行都能下钻"));
        addCard(g5b);

        LinearLayout g6 = card("备份与恢复");
        g6.addView(step(1, "设置 → 导出数据：生成 CSV 存到手机「下载」文件夹"));
        g6.addView(step(2, "设置 → 导入数据：选文件恢复，会覆盖当前数据并二次确认"));
        g6.addView(tip("换手机前导出一份，是最稳的备份方式"));
        addCard(g6);

        LinearLayout g7 = card("隐私");
        g7.addView(step(1, "没有账号、没有网络权限，全程离线可用"));
        g7.addView(step(2, "数据只存在本机应用目录，卸载即清除"));
        g7.addView(step(3, "不收集任何信息，也没有广告"));
        addCard(g7);

        column.addView(Ui.spacer(act, 12));
    }

    private void addCard(View card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(18);
        lp.rightMargin = Theme.dp(18);
        lp.topMargin = Theme.dp(14);
        column.addView(card, lp);
    }

    private LinearLayout card(String title) {
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Theme.round(Theme.card, 18f));
        box.setElevation(Theme.dpf(1.5f));
        Ui.pad(box, 20, 16, 20, 16);
        box.addView(Ui.tvM(act, title, 15.5f, Theme.text));
        return box;
    }

    private View step(int index, String text) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(12);

        TextView num = Ui.tvM(act, String.valueOf(index), 11f, Theme.accent);
        num.setGravity(Gravity.CENTER);
        num.setBackground(Theme.round(Theme.accentSoft, 9f));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Theme.dp(18), Theme.dp(18));
        nlp.topMargin = Theme.dp(1);
        row.addView(num, nlp);

        TextView t = Ui.tv(act, text, 13.5f, Theme.text2);
        t.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(10);
        row.addView(t, tlp);

        row.setLayoutParams(lp);
        return row;
    }

    private View tip(String text) {
        TextView t = Ui.tv(act, text, 12f, Theme.text3);
        t.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(12);
        t.setLayoutParams(lp);
        return t;
    }
}
