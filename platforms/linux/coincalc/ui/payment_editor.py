"""Same editor in the converter and preferences. Values belong to a billing currency."""
from gi.repository import Gtk
from ..i18n import tr
from ..catalog import catalog
from ..payments import NETWORKS, BADGES, MARKETS, LANGS, choose, issuers, networks, number, selected


class PaymentEditor(Gtk.Box):
    def __init__(self, settings, code, changed):
        super().__init__(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        self.settings = settings
        self.code = code
        self.changed = changed
        self.refresh()

    def refresh(self):
        while self.get_first_child():
            self.remove(self.get_first_child())
        s, code = self.settings, self.code
        if code not in MARKETS:
            return
        t = lambda key: tr(s.language, key)
        p = s.cards.setdefault(code, {})
        card = selected(code, p)
        network, iso, bank = card["brand"], card["country"], card["bank"]

        def change(key, value):
            new = choose(code, p, key, value)
            p.clear()
            p.update(new)
            s.save()
            self.refresh()
            self.changed()

        def menu(key, label, entries, current):
            values = list(entries)
            dd = Gtk.DropDown.new_from_strings(list(entries.values()))
            dd.set_selected(values.index(current) if current in values else 0)
            dd.set_tooltip_text(t(label))
            dd.connect("notify::selected", lambda w, _: change(key, values[w.get_selected()]))
            row = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
            row.append(Gtk.Label(label=t(label), xalign=0))
            row.append(dd)
            self.append(row)

        self.append(Gtk.Label(label=t("card_brand")+" · "+network, xalign=0, wrap=True))
        group = None
        available = networks(code, iso) or NETWORKS
        for i, (brand, badge) in enumerate(zip(NETWORKS, BADGES)):
            if i in (0, 4):
                row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, homogeneous=True)
                row.add_css_class("linked")
                self.append(row)
            btn = Gtk.ToggleButton(label=badge, tooltip_text=brand)
            if group is not None:
                btn.set_group(group)
            else:
                group = btn
            btn.add_css_class("coincalc-mini-toggle")
            btn.set_active(brand == network)
            btn.set_sensitive(brand in available)
            btn.connect("toggled", lambda w, b=brand: change("brand", b) if w.get_active() else None)
            row.append(btn)
        loc = LANGS.index(s.language) if s.language in LANGS else 1
        countries = {k: v[0][loc] for k, v in MARKETS[code].items()}
        if len(countries) > 1:
            countries = {"": t("card_unknown")} | countries
        menu("country", "issuing_country", countries, iso)
        banks = {"":t("card_unknown"), **{k:k for k in issuers(code, iso, network)}, "other":t("card_other")}
        menu("bank", "card_bank", banks, bank)
        if products := catalog().products(code, iso, network, bank):
            menu("product", "card_product", {"": t("card_unknown")} | products, card["product"])
        extra = Gtk.Expander(label=t("card_adjust"), expanded=bank == "other")
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=4)
        box.append(Gtk.Label(label=t("card_tip"), wrap=True, max_width_chars=24, xalign=0))
        def update(entry, field):
            txt = entry.get_text().strip()
            valid = number(txt, 1e12 if field=="rate" else 1000)
            if txt and (valid is None or (field=="rate" and not valid)):
                entry.add_css_class("error")
                return
            entry.remove_css_class("error")
            p.update(selected(code, p))
            p[field] = txt
            if field == "rate":
                p["pair"] = s.currencies[0]
            s.save()
            self.changed()
        for key in ("rate", "spread", "tax"):
            entry = Gtk.Entry()
            label = t("card_"+key)
            box.append(Gtk.Label(label=label, xalign=0, wrap=True))
            if key != "rate" or p.get("pair")==s.currencies[0]:
                entry.set_text(p.get(key, ""))
            entry.set_placeholder_text(t("card_missing"))
            entry.connect("changed", update, key)
            box.append(entry)
        extra.set_child(box)
        self.append(extra)
