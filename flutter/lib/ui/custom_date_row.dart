import 'dart:io' show Platform;
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/date_time_format.dart';
import '../services/i18n.dart';

class CustomDateRangeControls extends StatefulWidget {
  final String lang;
  final String dateFormat;
  final String startIso;
  final String endIso;
  final void Function(String startIso, String endIso) onApply;

  const CustomDateRangeControls({
    super.key,
    required this.lang,
    required this.dateFormat,
    required this.startIso,
    required this.endIso,
    required this.onApply,
  });

  @override
  State<CustomDateRangeControls> createState() => _CustomDateRangeControlsState();
}

class _CustomDateRangeControlsState extends State<CustomDateRangeControls> {
  late String _startIso;
  late String _endIso;
  String? _errorKey;

  bool get _isDesktop => !kIsWeb && (Platform.isLinux || Platform.isWindows || Platform.isMacOS);

  @override
  void initState() {
    super.initState();
    _startIso = widget.startIso;
    _endIso = widget.endIso;
    _errorKey = validateCustomDateRange(_startIso, _endIso);
  }

  @override
  void didUpdateWidget(covariant CustomDateRangeControls oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.startIso != widget.startIso || oldWidget.endIso != widget.endIso) {
      _startIso = widget.startIso;
      _endIso = widget.endIso;
      _errorKey = validateCustomDateRange(_startIso, _endIso);
    }
  }

  void _updateIso(bool isStart, String? iso) {
    setState(() {
      if (isStart) {
        _startIso = iso ?? '';
      } else {
        _endIso = iso ?? '';
      }
      _errorKey = validateCustomDateRange(_startIso, _endIso);
    });
  }

  Future<void> _openCalendar(bool isStart) async {
    final currentIso = isStart ? _startIso : _endIso;
    final parsed = DateTime.tryParse(currentIso) ?? DateTime.now();
    final today = DateTime.now();
    final initial = parsed.isAfter(today) ? today : parsed;

    if (!_isDesktop) {
      final picked = await showDatePicker(
        context: context,
        initialDate: initial,
        firstDate: DateTime(1990),
        lastDate: today,
      );
      if (picked != null && mounted) {
        final iso =
            '${picked.year.toString().padLeft(4, '0')}-${picked.month.toString().padLeft(2, '0')}-${picked.day.toString().padLeft(2, '0')}';
        _updateIso(isStart, iso);
        if (_errorKey == null) widget.onApply(_startIso, _endIso);
      }
      return;
    }

    // Desktop built-in app calendar popup
    DateTime temp = initial;
    await showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(tr(widget.lang, isStart ? 'custom_start_date' : 'custom_end_date')),
        content: SizedBox(
          width: 320,
          height: 320,
          child: CalendarDatePicker(
            initialDate: initial,
            firstDate: DateTime(1990),
            lastDate: today,
            onDateChanged: (d) {
              temp = d;
              final iso =
                  '${d.year.toString().padLeft(4, '0')}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';
              _updateIso(isStart, iso);
              Navigator.pop(ctx);
            },
          ),
        ),
        actions: [
          TextButton(
            onPressed: () {
              final iso =
                  '${temp.year.toString().padLeft(4, '0')}-${temp.month.toString().padLeft(2, '0')}-${temp.day.toString().padLeft(2, '0')}';
              _updateIso(isStart, iso);
              Navigator.pop(ctx);
            },
            child: const Text('OK'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final errColor = isDark ? const Color(0xFFF87171) : const Color(0xFFDC2626);
    final errBorder = isDark ? const Color(0xFFF87171).withValues(alpha: 0.65) : const Color(0xFFDC2626).withValues(alpha: 0.55);
    final errBg = isDark ? const Color(0xFFF87171).withValues(alpha: 0.10) : const Color(0xFFDC2626).withValues(alpha: 0.07);

    return Padding(
      padding: const EdgeInsets.only(top: 8, bottom: 4),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Wrap(
            spacing: 10,
            runSpacing: 8,
            crossAxisAlignment: WrapCrossAlignment.center,
            children: [
              _DateFieldUnit(
                label: tr(widget.lang, 'custom_start_date'),
                iso: _startIso,
                lang: widget.lang,
                dateFormat: widget.dateFormat,
                isDesktop: _isDesktop,
                invalid: _errorKey != null,
                errColor: errColor,
                onChanged: (iso) => _updateIso(true, iso),
                onOpenCalendar: () => _openCalendar(true),
              ),
              _DateFieldUnit(
                label: tr(widget.lang, 'custom_end_date'),
                iso: _endIso,
                lang: widget.lang,
                dateFormat: widget.dateFormat,
                isDesktop: _isDesktop,
                invalid: _errorKey != null,
                errColor: errColor,
                onChanged: (iso) => _updateIso(false, iso),
                onOpenCalendar: () => _openCalendar(false),
              ),
              FilledButton(
                onPressed: _errorKey == null ? () => widget.onApply(_startIso, _endIso) : null,
                child: Text(tr(widget.lang, 'custom_apply')),
              ),
            ],
          ),
          if (_errorKey != null)
            Container(
              margin: const EdgeInsets.only(top: 8),
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              decoration: BoxDecoration(
                color: errBg,
                border: Border.all(color: errBorder, width: 1.0),
                borderRadius: BorderRadius.circular(8),
              ),
              child: Text(
                tr(widget.lang, _errorKey!),
                style: TextStyle(color: errColor, fontSize: 12.5, fontWeight: FontWeight.w500),
              ),
            ),
        ],
      ),
    );
  }
}

class _DateFieldUnit extends StatefulWidget {
  final String label;
  final String iso;
  final String lang;
  final String dateFormat;
  final bool isDesktop;
  final bool invalid;
  final Color errColor;
  final ValueChanged<String?> onChanged;
  final VoidCallback onOpenCalendar;

  const _DateFieldUnit({
    required this.label,
    required this.iso,
    required this.lang,
    required this.dateFormat,
    required this.isDesktop,
    required this.invalid,
    required this.errColor,
    required this.onChanged,
    required this.onOpenCalendar,
  });

  @override
  State<_DateFieldUnit> createState() => _DateFieldUnitState();
}

class _DateFieldUnitState extends State<_DateFieldUnit> {
  final _c1 = TextEditingController();
  final _c2 = TextEditingController();
  final _c3 = TextEditingController();
  final _f2 = FocusNode();
  final _f3 = FocusNode();
  bool _syncing = false;

  @override
  void initState() {
    super.initState();
    _syncFromIso();
  }

  @override
  void didUpdateWidget(covariant _DateFieldUnit oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.iso != widget.iso || oldWidget.lang != widget.lang || oldWidget.dateFormat != widget.dateFormat) {
      _syncFromIso();
    }
  }

  void _syncFromIso() {
    if (!widget.isDesktop) return;
    final parts = splitIsoToParts(widget.iso, widget.lang, widget.dateFormat);
    _syncing = true;
    if (_c1.text != parts[0] && parts[0].isNotEmpty) _c1.text = parts[0];
    if (_c2.text != parts[1] && parts[1].isNotEmpty) _c2.text = parts[1];
    if (_c3.text != parts[2] && parts[2].isNotEmpty) _c3.text = parts[2];
    if (parts[0].isEmpty && widget.iso.isNotEmpty) {
      _c1.clear();
      _c2.clear();
      _c3.clear();
    }
    _syncing = false;
  }

  void _onSegChanged(int idx, String v, int maxLen) {
    if (_syncing) return;
    if (v.length >= maxLen) {
      if (idx == 0) _f2.requestFocus();
      if (idx == 1) _f3.requestFocus();
    }
    widget.onChanged(partsToIso(_c1.text, _c2.text, _c3.text, widget.lang, widget.dateFormat));
  }

  @override
  void dispose() {
    _c1.dispose();
    _c2.dispose();
    _c3.dispose();
    _f2.dispose();
    _f3.dispose();
    super.dispose();
  }

  Widget _segBox(TextEditingController ctrl, String hint, int maxLen, int idx, {FocusNode? node}) {
    return SizedBox(
      width: maxLen == 4 ? 46 : 28,
      child: TextField(
        controller: ctrl,
        focusNode: node,
        textAlign: TextAlign.center,
        maxLength: maxLen,
        keyboardType: TextInputType.number,
        inputFormatters: [FilteringTextInputFormatter.digitsOnly],
        style: const TextStyle(fontSize: 13),
        decoration: InputDecoration(
          counterText: '',
          isDense: true,
          contentPadding: const EdgeInsets.symmetric(vertical: 6),
          border: InputBorder.none,
          hintText: hint,
        ),
        onChanged: (v) => _onSegChanged(idx, v, maxLen),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final borderColor = widget.invalid ? widget.errColor : Theme.of(context).colorScheme.outline.withValues(alpha: 0.65);

    if (!widget.isDesktop) {
      final parsed = DateTime.tryParse(widget.iso);
      final text = parsed != null ? formatAppDate(parsed, widget.lang, widget.dateFormat) : '--/--/----';
      return OutlinedButton.icon(
        onPressed: widget.onOpenCalendar,
        style: OutlinedButton.styleFrom(
          side: BorderSide(color: borderColor, width: 1.0),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
        ),
        icon: const Icon(Icons.calendar_today, size: 16),
        label: Text('${widget.label}: $text', style: const TextStyle(fontSize: 12.5)),
      );
    }

    final ph = getDatePlaceholders(widget.lang, widget.dateFormat);
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Text('${widget.label}: ', style: Theme.of(context).textTheme.bodySmall),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 6),
          decoration: BoxDecoration(
            border: Border.all(color: borderColor, width: 1.0),
            borderRadius: BorderRadius.circular(8),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              _segBox(_c1, ph[0], ph[0].length, 0),
              const Text('/', style: TextStyle(fontWeight: FontWeight.w500)),
              _segBox(_c2, ph[1], ph[1].length, 1, node: _f2),
              const Text('/', style: TextStyle(fontWeight: FontWeight.w500)),
              _segBox(_c3, ph[2], ph[2].length, 2, node: _f3),
            ],
          ),
        ),
        IconButton(
          onPressed: widget.onOpenCalendar,
          icon: const Icon(Icons.calendar_today, size: 18),
          tooltip: tr(widget.lang, 'custom_pick_date'),
        ),
      ],
    );
  }
}
