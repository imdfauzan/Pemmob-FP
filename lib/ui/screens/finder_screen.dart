import 'package:material_ui/material_ui.dart';

import '../../core/constants/app_tabs.dart';
import '../widgets/empty_screen_placeholder.dart';

/// Screen 2: Precision Finder arrow & distance view (Stage 1 placeholder).
class FinderScreen extends StatelessWidget {
  const FinderScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const EmptyScreenPlaceholder(
      tab: AppTab.finder,
      subtitle: 'Layar Finder (panah & jarak) — belum diisi.',
    );
  }
}
