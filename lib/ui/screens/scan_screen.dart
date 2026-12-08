import 'package:material_ui/material_ui.dart';

import '../../core/constants/app_tabs.dart';
import '../widgets/empty_screen_placeholder.dart';

/// Screen 3: Room signboard OCR scanner view (Stage 1 placeholder).
class ScanScreen extends StatelessWidget {
  const ScanScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const EmptyScreenPlaceholder(
      tab: AppTab.scan,
      subtitle: 'Layar Scan papan ruangan (OCR) — belum diisi.',
    );
  }
}
