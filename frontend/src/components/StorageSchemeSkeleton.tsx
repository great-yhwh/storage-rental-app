import React from 'react';
import {StyleSheet, View} from 'react-native';

import {schemeStyles} from '../styles';
import {CorridorView} from './CorridorView';
import {Skeleton} from './Skeleton';

export const StorageSchemeSkeleton: React.FC = () => {
  return (
    <View style={schemeStyles.schemeContainer}>
      {/* План этажа со скелетонами ячеек */}
      <View style={schemeStyles.floorPlanCard}>
        <View style={schemeStyles.planGrid}>
          {/* Левый ряд (Ряд A) */}
          <View style={schemeStyles.unitColumn}>
            {[1, 2, 3, 4].map(idx => (
              <View key={`skel-a-${idx}`} style={[schemeStyles.unitBox, styles.skeletonUnitBox]}>
                <View style={styles.unitTopRow}>
                  <Skeleton width={38} height={14} borderRadius={4} />
                  <Skeleton width={14} height={14} borderRadius={7} />
                </View>
                <View style={styles.unitBottomRow}>
                  <Skeleton width={30} height={12} borderRadius={3} />
                  <Skeleton width={48} height={12} borderRadius={3} />
                </View>
              </View>
            ))}
          </View>

          {/* Коридор */}
          <CorridorView />

          {/* Правый ряд (Ряд B) */}
          <View style={schemeStyles.unitColumn}>
            {[1, 2, 3, 4].map(idx => (
              <View key={`skel-b-${idx}`} style={[schemeStyles.unitBox, styles.skeletonUnitBox]}>
                <View style={styles.unitTopRow}>
                  <Skeleton width={38} height={14} borderRadius={4} />
                  <Skeleton width={14} height={14} borderRadius={7} />
                </View>
                <View style={styles.unitBottomRow}>
                  <Skeleton width={30} height={12} borderRadius={3} />
                  <Skeleton width={48} height={12} borderRadius={3} />
                </View>
              </View>
            ))}
          </View>
        </View>
      </View>

      {/* Скелетон нижней карточки выбранного бокса */}
      <View style={styles.detailsCardSkeleton}>
        <View style={styles.detailsTopRow}>
          <Skeleton width={130} height={20} borderRadius={6} />
          <Skeleton width={80} height={20} borderRadius={6} />
        </View>

        <Skeleton width="60%" height={14} borderRadius={4} style={{marginBottom: 16}} />

        {/* Кнопка "Забронировать" */}
        <Skeleton width="100%" height={48} borderRadius={12} />
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  skeletonUnitBox: {
    backgroundColor: '#FFFFFF',
    borderColor: '#EFECE6',
    justifyContent: 'space-between',
  },
  unitTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  unitBottomRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  detailsCardSkeleton: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 16,
    marginTop: 16,
    borderWidth: 1,
    borderColor: '#ECE8DF',
  },
  detailsTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
});
