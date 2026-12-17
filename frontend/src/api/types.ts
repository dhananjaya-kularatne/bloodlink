// Shapes of the JSON the BloodLink API sends and receives.

export type BloodGroup = 'O_NEG' | 'O_POS' | 'A_NEG' | 'A_POS' | 'B_NEG' | 'B_POS' | 'AB_NEG' | 'AB_POS'

export type District = string

export interface Me {
  id: string
  username: string | null
  email: string | null
  givenName: string | null
  familyName: string | null
  roles: string[]
  hospitalId: string | null
}

export interface Hospital {
  id: string
  name: string
  district: District
  active: boolean
  createdAt: string
}

export interface Member {
  id: string
  username: string | null
  email: string | null
  givenName: string | null
  familyName: string | null
  role: 'hospital_admin' | 'hospital_staff' | null
}

export interface DonorProfile {
  bloodGroup: BloodGroup
  district: District
  phone: string
  dateOfBirth: string
  lastDonationDate: string | null
  available: boolean
  fullName: string | null
  updatedAt: string
}

export type Urgency = 'NORMAL' | 'URGENT'

export type RequestStatus = 'OPEN' | 'FULFILLED' | 'CANCELLED' | 'EXPIRED'

export interface BloodRequest {
  id: string
  bloodGroup: BloodGroup
  unitsNeeded: number
  urgency: Urgency
  neededBy: string
  notes: string | null
  status: RequestStatus
  createdAt: string
  matchedDonors: number
}

export type MatchStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'DONATED'

/** A request as a matched donor sees it; the ID is the match's. status is the donor's answer, requestStatus the request's. */
export interface MatchedRequest {
  id: string
  hospitalName: string
  district: District
  bloodGroup: BloodGroup
  urgency: Urgency
  neededBy: string
  status: MatchStatus
  matchedAt: string
  requestStatus: RequestStatus
}

/** A donation a hospital confirmed, as the donor sees it; the ID is the match's. */
export interface Donation {
  id: string
  hospitalName: string
  district: District
  donatedOn: string
}

/** A matched donor as the hospital sees them. Name, phone and blood group are sent only once the donor accepts. */
export interface DonorMatch {
  id: string
  status: MatchStatus
  respondedAt: string | null
  donatedOn?: string | null
  name?: string | null
  phone?: string
  bloodGroup?: BloodGroup
}
