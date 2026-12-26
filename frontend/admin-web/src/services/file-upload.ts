import axios from 'axios'
import httpClient from './http-client'

interface UploadSession {
  uploadNo: string
  uploadUrl: string
}

interface FileMetadata {
  fileNo: string
}

export async function uploadImageFile(
  file: File,
  businessType: string,
  villageId?: number | null,
): Promise<string> {
  if (!file.type.startsWith('image/')) {
    throw new Error('仅支持上传图片')
  }
  const sessionResponse = await httpClient.post<{ data: UploadSession }>(
    '/files/upload-sessions',
    {
      originalName: file.name,
      mimeType: file.type,
      sizeBytes: file.size,
      villageId: villageId || undefined,
      businessType,
    },
  )
  const session = sessionResponse.data.data
  await axios.put(session.uploadUrl, file, {
    headers: { 'Content-Type': file.type },
  })
  const confirmResponse = await httpClient.post<{ data: FileMetadata }>(
    `/files/${encodeURIComponent(session.uploadNo)}/confirm`,
  )
  return confirmResponse.data.data.fileNo
}
