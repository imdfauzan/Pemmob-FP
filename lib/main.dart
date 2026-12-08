import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'core/theme/app_theme.dart';
import 'ui/navigation/app_shell.dart';

void main() {
  runApp(
    const ProviderScope(
      child: NavBuildingApp(),
    ),
  );
}

/// Root application widget for NavBuilding.
class NavBuildingApp extends StatelessWidget {
  const NavBuildingApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'NavBuilding',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(),
      darkTheme: AppTheme.dark(),
      themeMode: ThemeMode.system,
      home: const AppShell(),
    );
  }
}
