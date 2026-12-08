import 'package:material_ui/material_ui.dart';

import '../../core/constants/app_tabs.dart';
import '../widgets/empty_screen_placeholder.dart';

/// Screen 1: Map & floor plan view (Stage 1 placeholder).
class MapScreen extends StatelessWidget {
  const MapScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const EmptyScreenPlaceholder(
      tab: AppTab.map,
      subtitle: 'Layar Peta (OSM & denah lantai 7 / 9) — belum diisi.',
    );
  }
}
