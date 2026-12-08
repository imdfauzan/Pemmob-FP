import 'package:material_ui/material_ui.dart';

import '../../core/constants/app_tabs.dart';
import '../widgets/empty_screen_placeholder.dart';

/// Screen 4: Gemini chat assistant view (Stage 1 placeholder).
class AssistantScreen extends StatelessWidget {
  const AssistantScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const EmptyScreenPlaceholder(
      tab: AppTab.assistant,
      subtitle: 'Layar Asisten chat — belum diisi.',
    );
  }
}
