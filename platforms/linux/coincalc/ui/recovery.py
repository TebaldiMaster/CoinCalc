"""Windows for a failed update, a damaged catalog and a notice about a card in use."""
import threading

from gi.repository import Adw, GLib, Gtk

from ..catalog import catalog
from ..formatting import format_datetime_str
from ..i18n import tr
from ..logger import log_event


def restore_dialog(parent, settings, done):
    """Lists the copies that can be used. Only the chosen one is restored, then calls `done` with the result."""
    lang = settings.language
    copies = catalog().backups()
    damaged = catalog().damaged
    texts = (["catalog_damaged"] if damaged and copies else []) + ["catalog_restore_body" if copies else "catalog_no_copy"]
    dialog = Adw.MessageDialog(
        transient_for=parent,
        heading=tr(lang, "catalog_restore_title"),
        body="\n\n".join(tr(lang, key) for key in texts),
    )
    dialog.add_response("cancel", tr(lang, "cancel_btn") if copies else "OK")
    if not copies:
        dialog.present()
        return
    dialog.add_response("restore", tr(lang, "catalog_restore"))
    dialog.set_response_appearance("restore", Adw.ResponseAppearance.DESTRUCTIVE)
    dialog.set_response_enabled("restore", False)
    dialog.set_default_response("cancel")
    dialog.set_close_response("cancel")
    choices = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
    chosen = []
    first = None
    for package in copies:
        origin = tr(lang, "catalog_from_app" if package.bundled else "catalog_from_download")
        date = format_datetime_str(package.date, lang, settings.date_format, settings.time_format)
        label = Gtk.Label(label=f"{origin} · {package.version}\n{date}", wrap=True, xalign=0)
        check = Gtk.CheckButton(child=label, group=first)
        first = first or check

        def _on_toggled(button: Gtk.CheckButton, digest: str = package.digest) -> None:
            if button.get_active():
                chosen[:] = [digest]
                dialog.set_response_enabled("restore", True)

        check.connect("toggled", _on_toggled)
        choices.append(check)
    dialog.set_extra_child(choices)

    def _worker() -> None:  # an update in progress may hold the catalog
        try:
            ok = catalog().restore(chosen[0])
        except OSError as exc:
            log_event("CATALOG_ERR", str(exc))
            ok = False
        GLib.idle_add(done, ok)

    def _on_response(_d: Adw.MessageDialog, response: str) -> None:
        if response == "restore":
            threading.Thread(target=_worker, daemon=True).start()

    dialog.connect("response", _on_response)
    dialog.present()


def notice_dialog(parent, lang, heading, body, responses, on_response):
    """Window with a voluntary offer of feedback. `responses` are (id, text), and the last one is suggested."""
    dialog = Adw.MessageDialog(transient_for=parent, heading=heading, body=body)
    for name, text in responses:
        dialog.add_response(name, text)
    dialog.set_response_appearance(responses[-1][0], Adw.ResponseAppearance.SUGGESTED)
    dialog.set_default_response(responses[-1][0])
    dialog.set_close_response("cancel")
    feedback = Gtk.Button(label=tr(lang, "failure_feedback"), halign=Gtk.Align.CENTER, css_classes=["flat"])

    def ask_feedback(_button):
        dialog.response("feedback")
        dialog.close()
    feedback.connect("clicked", ask_feedback)
    dialog.set_extra_child(feedback)
    dialog.connect("response", lambda _d, name: on_response(name))
    dialog.present()
