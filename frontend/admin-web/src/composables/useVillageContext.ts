import { computed } from 'vue'
import { useSessionStore } from '../stores/session'

export function useVillageContext() {
  const session = useSessionStore()
  const villageId = computed<number>({
    get: () => session.activeVillageId,
    set: (value) => session.setActiveVillageId(value),
  })
  return { session, villageId }
}
