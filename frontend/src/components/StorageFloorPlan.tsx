import React from 'react';
import {View} from 'react-native';

import {schemeStyles} from '../styles';
import {CorridorView} from './CorridorView';
import {StorageUnit, StorageUnitBox} from './StorageUnitBox';

interface StorageFloorPlanProps {
  rowAUnits: StorageUnit[];
  rowBUnits: StorageUnit[];
  selectedUnit: StorageUnit | null;
  checkUnitMatchesFilter: (unit: StorageUnit) => boolean;
  onUnitPress: (unit: StorageUnit) => void;
}

export const StorageFloorPlan: React.FC<StorageFloorPlanProps> = ({
  rowAUnits,
  rowBUnits,
  selectedUnit,
  checkUnitMatchesFilter,
  onUnitPress,
}) => {
  return (
    <View style={schemeStyles.floorPlanCard}>
      <View style={schemeStyles.planGrid}>
        {/* Ряд A (слева) */}
        <View style={schemeStyles.unitColumn}>
          {rowAUnits.map(unit => (
            <StorageUnitBox
              key={unit.id}
              unit={unit}
              isSelected={selectedUnit?.id === unit.id}
              isDimmed={!checkUnitMatchesFilter(unit)}
              onPress={onUnitPress}
            />
          ))}
        </View>

        {/* Центральный коридор со стрелками */}
        <CorridorView />

        {/* Ряд B (справа) */}
        <View style={schemeStyles.unitColumn}>
          {rowBUnits.map(unit => (
            <StorageUnitBox
              key={unit.id}
              unit={unit}
              isSelected={selectedUnit?.id === unit.id}
              isDimmed={!checkUnitMatchesFilter(unit)}
              onPress={onUnitPress}
            />
          ))}
        </View>
      </View>
    </View>
  );
};
