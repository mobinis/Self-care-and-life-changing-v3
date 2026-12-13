import {
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth';
import { auth } from './googleDriveService';

export interface AccountIdentityState {
  signedIn: boolean;
  uid: string | null;
  email: string | null;
  displayName: string | null;
  photoURL: string | null;
  providerId: string | null;
  workspaceScopesGranted: boolean;
}

const EMPTY_IDENTITY: AccountIdentityState = {
  signedIn: false,
  uid: null,
  email: null,
  displayName: null,
  photoURL: null,
  providerId: null,
  workspaceScopesGranted: false,
};

// Pure identity GoogleAuthProvider (zero Drive/Gmail/Calendar API scopes requested upfront).
// Users can authenticate cleanly with Gmail/Google first and optionally grant Workspace APIs later.
const basicGoogleIdentityProvider = new GoogleAuthProvider();
basicGoogleIdentityProvider.setCustomParameters({
  prompt: 'select_account',
});

export function mapFirebaseUserToIdentity(user: User | null): AccountIdentityState {
  if (!user) return EMPTY_IDENTITY;
  return {
    signedIn: true,
    uid: user.uid,
    email: user.email,
    displayName: user.displayName,
    photoURL: user.photoURL,
    providerId: user.providerData?.[0]?.providerId || 'google.com',
    workspaceScopesGranted: false,
  };
}

export function subscribeAccountIdentity(
  callback: (identity: AccountIdentityState) => void
): () => void {
  return onAuthStateChanged(auth, (user) => {
    callback(mapFirebaseUserToIdentity(user));
  });
}

export async function signInWithGoogleAccountOnly(): Promise<AccountIdentityState> {
  const result = await signInWithPopup(auth, basicGoogleIdentityProvider);
  // Intentional: we do NOT store any OAuth token in localStorage and do NOT request Workspace API scopes here.
  return mapFirebaseUserToIdentity(result.user);
}

export async function signOutGoogleAccount(): Promise<void> {
  await signOut(auth);
}

export function getCurrentAccountIdentity(): AccountIdentityState {
  return mapFirebaseUserToIdentity(auth.currentUser);
}
