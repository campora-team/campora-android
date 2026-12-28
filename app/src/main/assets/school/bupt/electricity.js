// Only interact with the published room picker and read-only detail pages.
(function (op, args) {
    if (location.origin !== "https://shgyfk.bupt.edu.cn") return null;
    const path = location.pathname;
    const all = (selector, root = document) => [...root.querySelectorAll(selector)];
    const text = e => (e?.innerText || "").trim();
    const visible = e => e && e.getClientRects().length > 0 && getComputedStyle(e).visibility !== "hidden";
    const find = (label, root = document) =>
        all("*", root).find(e => visible(e) && text(e) === label && !all("*", e).some(c => text(c) === label));
    function click(e) {
        if (!visible(e)) return null;
        e.click();
        return true;
    }
    const dialog = all('[role="dialog"]').find(visible);
    if (path === "/h5/bindroom") {
        if (op === "start") return click(find("请点击选择房间"));
        const tabs = dialog ? all('[role="tab"]', dialog) : [];
        const panel = dialog?.querySelector('[role="tabpanel"]:not([aria-hidden="true"])');
        if (op === "options" || op === "select") {
            if (!panel || tabs.length !== args.depth + 1) return null;
            const options = all('[role="menuitemradio"]:not([aria-disabled="true"])', panel).filter(visible);
            if (op === "select") return click(options.find(o => text(o) === args.value));
            return options.length ? options.map(text) : null;
        }
        if (op === "submit" && !dialog && find(args.address)) return click(find("确认"));
        if (op === "enter" && dialog && text(dialog).includes("是否确认进入" + args.address + "?"))
            return click(all("button", dialog).find(b => text(b) === "确认"));
    }
    if (path === "/h5/meterList" && op === "meter") {
        const label = find(args.meter);
        return label && text(label.parentElement).startsWith("电表") ? click(label) : null;
    }
    if (path.toLowerCase() === "/h5/chargedetail" && text(document.querySelector(".van-nav-bar__title")) === args.meter) {
        if (op === "history" && ["充值流水", "用电明细", "月用电账单"].includes(args.title))
            return click(find(args.title));
        if (op !== "read") return null;
        const field = name => text(find(name)?.nextElementSibling);
        const updated = field("数据更新时间");
        const balance = field("剩余金额(元)");
        if (!updated || !/^-?\d+(\.\d+)?$/.test(balance)) return null;
        return { balance, updated, usage: field("总用电量(度)"), prepaid: field("预付费余额"),
            subsidy: field("补助电余额"), days: field("预计可用时长(天)"), price: field("单价"),
            status: field("表计状态") };
    }
    if (!["/h5/bill", "/h5/energydetail", "/h5/chargerecords"].includes(path) || path !== args.path) return null;
    const date = document.querySelector(".bill-pill-bottom");
    if (op === "back") return click(document.querySelector(".van-nav-bar__left"));
    if (op === "calendar" && !all(".van-loading").some(visible)) return click(date);
    if (op === "period" && dialog) {
        const cols = all(".van-picker-column", dialog);
        const parts = args.period.split("-");
        if (parts.length !== cols.length) return null;
        for (let i = 0; i < parts.length; i++) {
            if (text(cols[i].querySelector(".van-picker-column__item--selected")) !== parts[i]) {
                const item = all("li", cols[i]).find(e => text(e) === parts[i]);
                if (item) item.click();
                return null;
            }
        }
        return click(dialog.querySelector(".van-picker__confirm"));
    }
    if (op !== "rows" || dialog || !date || all(".van-loading").some(visible)) return null;
    const period = text(date).match(/\d{4}(?:-\d{2})?/)?.[0];
    if (!period || (args.period && period !== args.period)) return null;
    const rows = [];
    const lines = document.body.innerText.split("\n").map(s => s.trim()).filter(Boolean);
    if (path === "/h5/bill") {
        for (const name of ["期初表码", "期末表码", "倍率", "月电量", "用电金额"]) {
            const val = text(find(name)?.nextElementSibling);
            if (/\d/.test(val)) rows.push([name, val]);
        }
    } else if (path === "/h5/energydetail") {
        for (let i = 0; i + 2 < lines.length; i++) {
            if (/^\d{8}$/.test(lines[i]) && lines[i+1] !== "--")
                rows.push([lines[i].slice(4,6)+"-"+lines[i].slice(6), lines[i+1]+" 度", lines[i+2] === "--" ? "—" : "¥"+lines[i+2]]);
        }
    } else {
        for (let i = 3; i < lines.length; i++) {
            if (/^\d{4}-\d\d-\d\d \d\d:\d\d:\d\d$/.test(lines[i]) && lines[i-1].endsWith("元"))
                rows.push([lines[i-3], lines[i], lines[i-1]]);
        }
    }
    return {period, rows};
})
