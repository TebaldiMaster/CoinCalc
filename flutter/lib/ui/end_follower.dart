import 'dart:async';

import 'package:flutter/widgets.dart';

/// Keeps a page at its end while it grows, such as when the chart data arrives after the tap.
/// It stops when the user drags the page, or after 15 seconds.
class EndFollower {
  EndFollower(this._controller);

  final ScrollController _controller;
  Timer? _limit;

  void start() {
    stop();
    _limit = Timer(const Duration(seconds: 15), stop);
    WidgetsBinding.instance.addPostFrameCallback((_) => _toEnd());
  }

  void stop() {
    _limit?.cancel();
    _limit = null;
  }

  bool onNotification(Notification n) {
    if (n is ScrollMetricsNotification && n.depth == 0) _toEnd();
    if (n is ScrollStartNotification && n.depth == 0 && n.dragDetails != null) stop();
    return false;
  }

  void _toEnd() {
    if (_limit == null || !_controller.hasClients) return;
    final end = _controller.position.maxScrollExtent;
    if (_controller.offset == end) return;
    _controller.animateTo(end, duration: const Duration(milliseconds: 350), curve: Curves.easeOut);
  }
}
