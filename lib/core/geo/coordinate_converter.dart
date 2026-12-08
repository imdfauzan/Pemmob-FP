import 'dart:math' as math;

import 'package:latlong2/latlong.dart';

import '../../data/models/building_data.dart';

/// Converts between local building coordinates (meters) and WGS84 [LatLng].
///
/// Follows PRD Section 9:
/// - `lat = lat0 + y / 111320`
/// - `lon = lon0 + x / (111320 * cos(lat0))`
class CoordinateConverter {
  CoordinateConverter(this.building)
    : _metersPerDegLon =
          _metersPerDegLat * math.cos(building.origin.lat * math.pi / 180.0);

  static const double _metersPerDegLat = 111320.0;

  final BuildingInfo building;
  final double _metersPerDegLon;

  /// Converts local meters `(x, y)` into geographic [LatLng].
  LatLng toLatLng(double x, double y) {
    final lat = building.origin.lat + (y / _metersPerDegLat);
    final lon = building.origin.lon + (x / _metersPerDegLon);
    return LatLng(lat, lon);
  }

  /// Converts a [BuildingNode]'s `(x, y)` coordinates into [LatLng].
  LatLng nodeToLatLng(BuildingNode node) => toLatLng(node.x, node.y);

  /// Converts geographic [LatLng] back to local meters `(x, y)`.
  ({double x, double y}) toLocalMeters(LatLng point) {
    final y = (point.latitude - building.origin.lat) * _metersPerDegLat;
    final x = (point.longitude - building.origin.lon) * _metersPerDegLon;
    return (x: x, y: y);
  }

  /// Geographic center of the building footprint.
  LatLng get buildingCenter {
    final c = building.corridor;
    return toLatLng((c.xMin + c.xMax) / 2.0, (c.yMin + c.yMax) / 2.0);
  }

  /// Corner points of the outer building footprint (`y = yMin - roomDepth` to `yMax + roomDepth`).
  List<LatLng> get buildingBoundsPolygon {
    final c = building.corridor;
    final yMin = c.yMin - building.roomDepthM;
    final yMax = c.yMax + building.roomDepthM;
    return [
      toLatLng(c.xMin, yMin),
      toLatLng(c.xMax, yMin),
      toLatLng(c.xMax, yMax),
      toLatLng(c.xMin, yMax),
    ];
  }

  /// Corner points of the walkable corridor (`y = yMin` to `yMax`).
  List<LatLng> get corridorPolygon {
    final c = building.corridor;
    return [
      toLatLng(c.xMin, c.yMin),
      toLatLng(c.xMax, c.yMin),
      toLatLng(c.xMax, c.yMax),
      toLatLng(c.xMin, c.yMax),
    ];
  }
}
