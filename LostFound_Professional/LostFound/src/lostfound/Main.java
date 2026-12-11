package lostfound;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lostfound.exception.InvalidItemException;
import lostfound.exception.ItemNotFoundException;
import lostfound.model.Category;
import lostfound.model.Item;
import lostfound.model.LostItem;
import lostfound.service.ItemService;
import lostfound.thread.MatchFinder;

public class Main {
    private static final int PORT =
            Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    private static final ItemService service = new ItemService();

    public static void main(String[] args) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("0.0.0.0", PORT), 0);
        server.createContext("/", Main::handle);
        server.start();
        System.out.println("Open http://localhost:" + PORT);
    }

    private static void handle(HttpExchange ex) throws IOException {
        String message = "";
        String keyword = "";
        try {
            String path = ex.getRequestURI().getPath();
            if (ex.getRequestMethod().equals("POST")) {
                var body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var form = parse(body);
                if (path.equals("/add")) {
                    Item item = service.add(form.get("type"), form.get("name"),
                            form.get("category"), form.get("place"), form.get("contact"));
                    message = "Saved " + item.getType() + " item #" + item.getId();
                } else if (path.equals("/return")) {
                    int id = Integer.parseInt(form.get("id"));   // wrapper class
                    service.markReturned(id);
                    message = "Item #" + id + " marked as returned";
                }
            } else {
                var query = parse(ex.getRequestURI().getRawQuery());
                keyword = query.getOrDefault("q", "");
            }
        } catch (InvalidItemException | ItemNotFoundException e) {
            message = "Error: " + e.getMessage();
        } catch (NumberFormatException e) {
            message = "Error: id must be a number";
        } finally {
            System.out.println(ex.getRequestMethod() + " " + ex.getRequestURI());
        }
        send(ex, page(message, keyword));
    }

    private static Map<String, String> parse(String data) {
        var map = new HashMap<String, String>();
        if (data == null || data.isEmpty()) return map;
        for (String pair : data.split("&")) {
            String[] parts = pair.split("=", 2);
            String value = parts.length > 1 ? parts[1] : "";
            map.put(parts[0], URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return map;
    }

    // Stops typed text from being treated as HTML
    private static String safe(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String page(String message, String keyword) {
        var html = new StringBuilder("""
            <!DOCTYPE html><html lang="en"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Campus Lost & Found</title><style>
            :root{--ink:#142b40;--accent:#245d75;--paper:#f5f7f8;--line:#dce4e8;--mx:50%;--my:30%}
            *{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:var(--paper);color:var(--ink);font:15px/1.55 system-ui,sans-serif}
            body:before{content:'';position:fixed;inset:0;pointer-events:none;background:radial-gradient(circle at var(--mx) var(--my),#245d7514,transparent 32%);z-index:-1}
            header{border-bottom:1px solid var(--line);background:#ffffffed;position:sticky;top:0;z-index:5;backdrop-filter:blur(12px)}
            nav,main,footer{max-width:1180px;margin:auto;padding:0 28px}nav{height:72px;display:flex;align-items:center;justify-content:space-between;gap:20px}.brand{display:flex;align-items:center;gap:12px;font-weight:750;letter-spacing:-.4px}.logo{background:var(--ink);color:white;border-radius:12px;width:40px;height:40px;display:grid;place-items:center;font-size:23px}nav a{color:var(--ink);text-decoration:none;font-size:13px;font-weight:650}nav .links{display:flex;gap:24px}
            main{padding-top:32px;padding-bottom:40px}.hero{position:relative;overflow:hidden;background:var(--ink);color:white;border-radius:24px;padding:48px 38px;min-height:255px;isolation:isolate}.hero-copy{position:relative;z-index:2;max-width:650px}.eyebrow{font-size:11px;letter-spacing:2px;font-weight:750;text-transform:uppercase;opacity:.8}h1{font-size:clamp(32px,5vw,56px);line-height:1.06;letter-spacing:-2px;margin:14px 0}p{margin:8px 0}.hero p{color:#dce4e8;max-width:460px}.orb{position:absolute;right:35px;top:10px;width:250px;height:250px;pointer-events:none;transition:transform .25s ease-out;opacity:.65}.ring{position:absolute;inset:20px;border:1px solid #ffffff50;border-radius:50%;animation:spin 24s linear infinite}.ring:nth-child(2){inset:48px;animation-direction:reverse}.ring:after{content:'';position:absolute;top:12px;left:35px;width:12px;height:12px;background:white;border-radius:50%}.orb svg{position:absolute;inset:80px;width:90px;height:90px;animation:float 5s ease-in-out infinite}
            .stats{display:grid;grid-template-columns:repeat(3,1fr);gap:14px;margin:20px 0}.stat,.panel{background:white;border:1px solid var(--line);border-radius:18px;box-shadow:0 5px 20px #142b4008}.stat{padding:20px;transition:transform .2s,box-shadow .2s}.stat:hover{transform:translateY(-4px);box-shadow:0 10px 25px #142b4015}.stat strong{display:block;font-size:30px;line-height:1.2}.muted{color:#526775;font-size:13px}.layout{display:grid;grid-template-columns:340px minmax(0,1fr);gap:20px;align-items:start}.panel{padding:24px;scroll-margin-top:90px;animation:enter .5s both}.panel h2{font-size:21px;letter-spacing:-.5px;margin:0 0 4px}.panel .intro{margin-bottom:20px}.fields{display:grid;gap:13px}label{display:grid;gap:5px;font-size:12px;font-weight:700}input,select,button{font:inherit}input,select{width:100%;min-width:0;padding:11px 12px;border:1px solid var(--line);border-radius:9px;background:white;color:var(--ink);outline:none;transition:border .2s,box-shadow .2s}input:focus,select:focus{border-color:var(--accent);box-shadow:0 0 0 3px #245d7520}button,.cta{border:0;border-radius:9px;background:var(--accent);color:white;padding:11px 15px;font-weight:700;cursor:pointer;transition:transform .15s,background .2s;text-decoration:none;display:inline-block}button:hover,.cta:hover{background:var(--ink);transform:translateY(-2px)}button:active{transform:scale(.97)}.cta{margin-top:18px;background:white;color:var(--ink)}.cta:hover{background:#dce4e8;color:var(--ink)}.search{display:flex;gap:8px;margin:18px 0}.filters{display:flex;gap:7px;flex-wrap:wrap;margin-bottom:15px}.filter{background:var(--paper);color:var(--ink);padding:7px 12px;font-size:12px}.filter[aria-pressed=true]{background:var(--ink);color:white}.tablewrap{overflow:auto}table{width:100%;border-collapse:collapse;font-size:13px}th{text-align:left;color:#526775;font-size:11px;text-transform:uppercase;letter-spacing:.6px}td,th{padding:12px 8px;border-bottom:1px solid var(--line);vertical-align:middle}tbody tr:hover{background:var(--paper)}td{overflow-wrap:anywhere}td button{font-size:11px;padding:7px 9px;white-space:nowrap}.tag{display:inline-block;border:1px solid var(--line);border-radius:20px;padding:3px 8px;font-size:11px;font-weight:750}.tag.found{background:#e7eff2;color:var(--accent)}.empty{padding:30px 12px;text-align:center;color:#526775}.matches{margin-top:20px}.matches ul{padding:0;list-style:none;margin:14px 0 0}.matches li{padding:12px;border:1px solid var(--line);border-radius:10px;margin-top:8px}.notice{margin:16px 0;padding:14px 18px;background:white;border:1px solid var(--line);border-left:4px solid var(--accent);border-radius:10px;animation:enter .35s both}footer{padding-bottom:30px;color:#526775;font-size:12px;display:flex;justify-content:space-between;gap:12px}a:focus-visible,button:focus-visible{outline:3px solid var(--accent);outline-offset:3px}[hidden]{display:none!important}@keyframes enter{from{opacity:0;transform:translateY(12px)}to{opacity:1;transform:translateY(0)}}@keyframes spin{to{transform:rotate(360deg)}}@keyframes float{50%{transform:translateY(-10px)}}@media(max-width:850px){.layout{grid-template-columns:1fr}.orb{opacity:.25}.hero{padding:32px 24px}}@media(max-width:520px){nav,main,footer{padding-left:15px;padding-right:15px}nav .links{gap:10px}.brand{font-size:13px}.stats{gap:7px}.stat{padding:12px}.stat strong{font-size:24px}.panel{padding:16px}.hero h1{letter-spacing:-1px}.orb{right:-90px}footer{flex-direction:column}}@media(prefers-reduced-motion:reduce){*,*:before,*:after{animation:none!important;transition:none!important;scroll-behavior:auto!important}}
            </style></head><body><header><nav><div class="brand"><span class="logo" aria-hidden="true">⌕</span> Campus / Lost & Found</div><div class="links"><a href="#report">Report</a><a href="#directory">Browse</a></div></nav></header><main>
            <section class="hero"><div class="hero-copy"><div class="eyebrow">Campus services / Recovery desk</div><h1>Lost something?<br>Find your way back.</h1><p>A single place to report missing belongings, discover found items and reconnect them with their owners.</p><a class="cta" href="#report">Report an item →</a></div><div class="orb" aria-hidden="true"><div class="ring"></div><div class="ring"></div><svg viewBox="0 0 100 100" fill="none" stroke="white" stroke-width="3"><circle cx="43" cy="43" r="27"/><path d="M63 63L86 86" stroke-linecap="round"/><path d="M43 30v26M30 43h26" opacity=".5"/></svg></div></section>
            """);
        int lost = 0, found = 0, returned = 0;
        for (Item i : service.all()) {
            if (i.isReturned()) returned++;
            else if (i instanceof LostItem) lost++;
            else found++;
        }
        html.append("<section class='stats' aria-label='Report statistics'><div class='stat'><span class='muted'>Open lost reports</span><strong>").append(lost)
            .append("</strong></div><div class='stat'><span class='muted'>Open found reports</span><strong>").append(found)
            .append("</strong></div><div class='stat'><span class='muted'>Returned reports</span><strong>").append(returned).append("</strong></div></section>");
        if (!message.isEmpty()) html.append("<div class='notice' role='status'>").append(safe(message)).append("</div>");
        html.append("""
            <div class="layout"><section class="panel" id="report"><div class="eyebrow">01 / Submit</div><h2>Report an item</h2><p class="muted intro">Provide details to help others identify the item.</p>
            <form class="fields" method="post" action="/add"><label>Report type<select name="type"><option>LOST</option><option>FOUND</option></select></label><label>Item name<input name="name" placeholder="e.g. Black wallet" required></label><label>Category<select name="category">
            """);
        for (Category c : Category.values()) html.append("<option>").append(c).append("</option>");
        html.append("""
            </select></label><label>Location<input name="place" placeholder="e.g. Library" required></label><label>Contact<input name="contact" placeholder="Email or phone" required></label><p class="muted">Contact details are visible to portal visitors.</p><button type="submit">Submit report →</button></form></section>
            <div><section class="panel" id="directory"><div class="eyebrow">02 / Explore</div><h2>Item directory</h2><p class="muted">Search reports or filter by status.</p>
            """);
        html.append("<form class='search' method='get' action='/'><input aria-label='Search reports' name='q' value=\"").append(safe(keyword)).append("\" placeholder='Search name or place'><button>Search</button></form>");
        html.append("""
            <div class="filters" aria-label="Filter reports"><button class="filter" data-filter="all" aria-pressed="true">All</button><button class="filter" data-filter="lost" aria-pressed="false">Lost</button><button class="filter" data-filter="found" aria-pressed="false">Found</button><button class="filter" data-filter="returned" aria-pressed="false">Returned</button></div><div class="tablewrap"><table><thead><tr><th>Item</th><th>Type</th><th>Location / Contact</th><th>Status</th></tr></thead><tbody>
            """);
        for (Item i : service.search(keyword)) {
            String type = i.getType().toLowerCase();
            html.append("<tr data-report='").append(i.isReturned() ? "returned" : type).append("'><td><b>").append(safe(i.getName())).append("</b><div class='muted'>#").append(i.getId()).append(" · ").append(i.getCategory()).append("</div></td><td><span class='tag ").append(type).append("'>").append(i.getType()).append("</span></td><td>").append(safe(i.getPlace())).append("<div class='muted'>").append(safe(i.getContact())).append("</div></td><td>");
            if (i.isReturned()) html.append("<span class='tag'>Returned</span>");
            else html.append("<form method='post' action='/return' class='return-form'><input type='hidden' name='id' value='").append(i.getId()).append("'><button>Mark returned</button></form>");
            html.append("</td></tr>");
        }
        html.append("</tbody></table></div><div id='empty' class='empty' hidden>No reports match this view.</div></section><section class='panel matches'><div class='eyebrow'>03 / Reconnect</div><h2>Possible matches</h2><p class='muted'>Suggestions based on item category and keywords.</p><ul>");
        int matches = 0;
        for (MatchFinder f : findMatches()) {
            for (Item m : f.getMatches()) {
                matches++;
                html.append("<li><b>Lost #").append(f.getLost().getId()).append(" · ").append(safe(f.getLost().getName())).append("</b><br><span class='muted'>Possible found report #").append(m.getId()).append(" at ").append(safe(m.getPlace())).append("</span></li>");
            }
        }
        if (matches == 0) html.append("<li class='muted'>No possible matches yet. New reports may help.</li>");
        return html.append("""
            </ul></section></div></div></main><footer><span>Campus Lost & Found · Student services</span><span>Java-powered portal · Reports reset when the server restarts.</span></footer><script>
            const reduced=matchMedia('(prefers-reduced-motion: reduce)');
            const orb=document.querySelector('.orb');
            window.addEventListener('pointermove',e=>{if(reduced.matches||e.pointerType==='touch')return;document.documentElement.style.setProperty('--mx',e.clientX+'px');document.documentElement.style.setProperty('--my',e.clientY+'px');orb.style.transform='translate('+((e.clientX/innerWidth-.5)*35)+'px,'+((e.clientY/innerHeight-.5)*35)+'px)';},{passive:true});
            const rows=[...document.querySelectorAll('tr[data-report]')];const filters=[...document.querySelectorAll('[data-filter]')];
            function filter(kind){let count=0;rows.forEach(r=>{r.hidden=kind!=='all'&&r.dataset.report!==kind;if(!r.hidden)count++;});document.getElementById('empty').hidden=count!==0;filters.forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.filter===kind)));}
            filters.forEach(b=>b.addEventListener('click',()=>filter(b.dataset.filter)));filter('all');
            document.querySelectorAll('.return-form').forEach(f=>f.addEventListener('submit',e=>{if(!confirm('Mark this item as returned?'))e.preventDefault();}));
            </script></body></html>
            """).toString();
    }

    private static List<MatchFinder> findMatches() {
        var finders = new ArrayList<MatchFinder>();
        for (Item item : service.all()) {
            if (item instanceof LostItem && !item.isReturned()) {
                var finder = new MatchFinder(item, service);
                finders.add(finder);
                finder.start();                 // threads run side by side
            }
        }
        for (MatchFinder finder : finders) {
            try {
                finder.join();                  // wait for each one to finish
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return finders;
    }

    private static void send(HttpExchange ex, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
