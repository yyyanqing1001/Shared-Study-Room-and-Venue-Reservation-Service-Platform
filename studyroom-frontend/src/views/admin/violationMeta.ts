/** 申诉状态下拉项，被 ViolationView 与 ViolationManage 共用 */
export const appealOptions = [
  { label: '全部申诉状态', value: '' },
  { label: '待处理', value: 'PENDING' },
  { label: '未申诉', value: 'NONE' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' }
]
