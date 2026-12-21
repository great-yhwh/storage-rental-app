import React, {useEffect, useState} from 'react';
import {Modal, SafeAreaView, ScrollView, Text, TouchableOpacity, View} from 'react-native';

import {filterStyles} from '../styles';

export interface FilterValues {
  area: number | null;
  onlyPromo: boolean;
}

interface StorageFilterModalProps {
  visible: boolean;
  initialFilters: FilterValues;
  availableAreas: number[];
  promoAreas?: number[];
  onClose: () => void;
  onApply: (filters: FilterValues) => void;
}

export const StorageFilterModal: React.FC<StorageFilterModalProps> = ({
  visible,
  initialFilters,
  availableAreas,
  promoAreas = [],
  onClose,
  onApply,
}) => {
  const [selectedArea, setSelectedArea] = useState<number | null>(initialFilters.area);
  const [onlyPromo, setOnlyPromo] = useState<boolean>(initialFilters.onlyPromo);

  useEffect(() => {
    if (visible) {
      setSelectedArea(initialFilters.area);
      setOnlyPromo(initialFilters.onlyPromo);
    }
  }, [visible, initialFilters]);

  const handleApply = () => {
    onApply({area: selectedArea, onlyPromo});
  };

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet">
      <SafeAreaView style={filterStyles.safeArea}>
        <ScrollView contentContainerStyle={filterStyles.scrollContent}>
          {/* Header */}
          <View style={filterStyles.header}>
            <Text style={filterStyles.headerTitle}>Фильтры</Text>
            <TouchableOpacity style={filterStyles.closeButton} onPress={onClose}>
              <Text style={filterStyles.closeButtonText}>✕</Text>
            </TouchableOpacity>
          </View>

          <View style={filterStyles.content}>
            {/* Секция: Площадь */}
            <View style={filterStyles.section}>
              <Text style={filterStyles.sectionTitle}>Площадь, м²</Text>
              <View style={filterStyles.grid}>
                {/* Любая */}
                <View style={filterStyles.gridItemWrapper}>
                  <TouchableOpacity
                    style={[
                      filterStyles.gridButton,
                      selectedArea === null && filterStyles.gridButtonActive,
                    ]}
                    activeOpacity={0.8}
                    onPress={() => setSelectedArea(null)}>
                    <Text
                      style={[
                        filterStyles.gridButtonText,
                        selectedArea === null && filterStyles.gridButtonTextActive,
                      ]}>
                      Любая
                    </Text>
                  </TouchableOpacity>
                </View>

                {/* Динамические опции */}
                {availableAreas.map(areaVal => {
                  const isActive = selectedArea === areaVal;
                  const hasPromo = promoAreas.includes(areaVal);

                  return (
                    <View key={String(areaVal)} style={filterStyles.gridItemWrapper}>
                      <TouchableOpacity
                        style={[filterStyles.gridButton, isActive && filterStyles.gridButtonActive]}
                        activeOpacity={0.8}
                        onPress={() => setSelectedArea(areaVal)}>
                        <Text
                          style={[
                            filterStyles.gridButtonText,
                            isActive && filterStyles.gridButtonTextActive,
                          ]}>
                          {areaVal}
                        </Text>
                      </TouchableOpacity>

                      {hasPromo && (
                        <View style={filterStyles.promoBadge}>
                          <Text style={filterStyles.promoBadgeText}>Акция</Text>
                        </View>
                      )}
                    </View>
                  );
                })}
              </View>
            </View>

            {/* Секция: Акции */}
            <View style={filterStyles.promoSection}>
              <Text style={filterStyles.sectionTitle}>Акции</Text>
              <TouchableOpacity
                style={filterStyles.promoCard}
                activeOpacity={0.85}
                onPress={() => setOnlyPromo(!onlyPromo)}>
                <Text style={filterStyles.promoCardLabel}>Только по акции</Text>
                <View style={[filterStyles.checkbox, onlyPromo && filterStyles.checkboxChecked]}>
                  {onlyPromo && <Text style={filterStyles.checkboxCheckmark}>✓</Text>}
                </View>
              </TouchableOpacity>
            </View>

            {/* Применить */}
            <View style={filterStyles.applyButtonContainer}>
              <TouchableOpacity
                style={filterStyles.applyButton}
                activeOpacity={0.85}
                onPress={handleApply}>
                <Text style={filterStyles.applyButtonText}>Применить фильтры</Text>
              </TouchableOpacity>
            </View>
          </View>
        </ScrollView>
      </SafeAreaView>
    </Modal>
  );
};

export default StorageFilterModal;
