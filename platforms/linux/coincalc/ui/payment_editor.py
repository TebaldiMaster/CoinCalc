"""Same editor in the converter and preferences. Values belong to a billing currency."""
from gi.repository import Gtk
from ..i18n import tr
from .theme import set_tip
from ..catalog import catalog
from ..payments import (NETWORKS, BADGES, MARKETS, LANGS, PREFERENCES, card_id, choose, issuers, networks, number,
                        preference, selected, set_preference)


def preference_menu(settings, key, scopes, changed):
    """Menu for the first scope. The others are where it can inherit from, before the global one."""
    lang, saved = settings.language, settings.card_prefs
    inherited, origin = preference(saved, key, *scopes[1:])
    name = lambda value: tr(lang, f"card_{key}_{value}")
    values = ("", *PREFERENCES[key])
    menu = Gtk.DropDown.new_from_strings(
        [f"{tr(lang, 'card_inherit')} ({origin or 'Global'}) · {name(inherited)}", *map(name, values[1:])])
    current = saved.get(scopes[0], {}).get(key)
    menu.set_selected(values.index(current) if current in values else 0)
    set_tip(menu, tr(lang, f"card_{key}"))

    def select(menu, _pspec):
        set_preference(saved, scopes[0], key, values[menu.get_selected()])
        settings.save()
        changed()
    menu.connect("notify::selected", select)
    box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
    box.append(Gtk.Label(label=tr(lang, f"card_{key}"), xalign=0, wrap=True))
    box.append(menu)
    return box


class PaymentEditor(Gtk.Box):
    def __init__(self, settings, code, changed):
        super().__init__(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        self.settings = settings
        self.code = code
        self.changed = changed
        self.prefs_open = False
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
        card_key = card_id(code, p)
        typed = s.card_prefs.get(card_key, {})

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
            set_tip(dd, t(label))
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
            own = s.card_prefs.setdefault(card_key, {})
            own[field] = txt
            if field == "rate":
                own["pair"] = s.currencies[0]
            s.save()
            self.changed()
        for key in ("rate", "spread", "tax"):
            entry = Gtk.Entry()
            label = t("card_"+key)
            box.append(Gtk.Label(label=label, xalign=0, wrap=True))
            if key != "rate" or typed.get("pair")==s.currencies[0]:
                entry.set_text(typed.get(key, ""))
            entry.set_placeholder_text(t("card_missing"))
            entry.connect("changed", update, key)
            box.append(entry)
        extra.set_child(box)
        self.append(extra)

        def preference_changed():
            self.refresh()
            self.changed()
        prefs = Gtk.Expander(label=t("card_prefs"), expanded=self.prefs_open)
        prefs.connect("notify::expanded", lambda w, _: setattr(self, "prefs_open", w.get_expanded()))
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=4)
        groups = [(f"{code} · {t('card_prefs_all')}", (code,))]
        if bank not in ("", "other"):
            name = catalog().products(code, iso, network, bank).get(card["product"])
            groups.append((" · ".join(filter(None, (bank, name))), (card_key, code)))
        for title, scopes in groups:
            box.append(Gtk.Label(label=title, xalign=0, wrap=True, css_classes=["heading"]))
            for key in PREFERENCES:
                box.append(preference_menu(s, key, scopes, preference_changed))
        prefs.set_child(box)
        self.append(prefs)
