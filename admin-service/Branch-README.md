# Branch Module (UC-11 Manage Branches)

This document describes everything related to **Branch** in the Admin Service: domain model, APIs, validation, where the code lives, and how to test all Branch APIs.

---

## 1. Overview

- **Use case:** UC-11 Manage Branches — reporting hierarchy and branch management.
- **Form scope:** Branch uses **District** and **Upazila (Chiefdom)** only. **Division** is out of scope for the current backend.
- **Uniqueness:** Branch **code** is unique per **tenant** (tenant-scoped).
- **listByUser:** Returns branches **assigned to the current user** (for AM/DM dropdowns and report filters) via the `user_branch` table.

### Branch API summary

| Endpoint | Method | Request | Response | Note |
|----------|--------|---------|----------|------|
| Create | POST | `/branch/create` | BranchRequestDTO | — |
| Update | PUT | `/branch/update` | BranchRequestDTO (with id) | id in path |
| Get by ID | GET | `/branch/{id}` | — | BranchDTO |
| List (search + pagination + filters) | POST | `/branch/list` | BranchListRequestDTO (searchTerm, skip, limit, sort; optional countryId, districtIds, chiefdomIds) | **entityList**: BranchResponseDTO (nested district, chiefdom). |
| **List by current user** | GET | `/branch/list-by-user` | — | **Use this for AM/DM scope** — returns only branches assigned to the current user. |
| **List by region filters** | POST | `/branch/list-by-region-filters` | BranchByRegionRequest (districtIds, chiefdomIds, unionIds) | Returns branches by district/chiefdom/union filters. |
| **List by unions (deprecated alias)** | POST | `/branch/list-by-unions` | BranchByRegionRequest (unionIds supported) | Backward-compatible alias to `/branch/list-by-region-filters`. |
| Delete | DELETE | `/branch/{id}` | — | — |

All require **Authorization**, **tenantId**, and **client** headers. For AM/DM (AREA_MANAGER, DIVISIONAL_MANAGER), use **list-by-user** to get branches assigned to the logged-in user; the full **list** returns all tenant branches (typically for SUPER_ADMIN).

---

## 2. Where Branch Code Lives

| Layer        | Location | Description |
|-------------|----------|-------------|
| **Entity**  | `common-service` → `common/model/entity/Branch.java` | JPA entity; table `branch`; extends `TenantBaseEntity`. |
| **UserBranch** | `common-service` → `common/model/entity/UserBranch.java` | User–branch assignment; table `user_branch`. |
| **DTOs**    | `common-service` → `BranchDTO.java`, `BranchRequestDTO.java`, `BranchListRequestDTO.java`; `admin-service` → `model/dto/BranchResponseDTO.java`, `BranchByRegionRequest.java` | BranchDTO for create/update/get-by-id/list-by-user. **BranchResponseDTO** for **list** and **region-filter list**. Request: **BranchListRequestDTO** for list; **BranchByRegionRequest** (districtIds/chiefdomIds/unionIds) for region-filter list. |
| **Repository** | `admin-service` → `repository/BranchRepository.java`, `UserBranchRepository.java` | Branch and UserBranch persistence. List: `findBranchList` (no filters), `findBranchListWithFilters` (countryId, districtIds, chiefdomIds). |
| **Service** | `admin-service` → `service/BranchService.java`, `service/impl/BranchServiceImpl.java` | CRUD, list with search/pagination and optional filters (countryId, districtIds, chiefdomIds), listByUser, getBranchesByRegionFilters. |
| **Controller** | `admin-service` → `controller/BranchController.java` | REST endpoints under `/branch`. |
| **Messages** | `admin-service` → `message/SuccessCode.java`, `message/ErrorCode.java`, `resources/success_messages.properties`, `resources/error_messages.properties` | Success 21010–21015; Branch errors 2107, 2108 in ErrorCode. |

---

## 3. Domain Model

### Branch (entity)

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| id | Long | — | PK, auto-generated. |
| name | String | Yes | Branch name. |
| code | String | Yes | Unique per tenant. |
| currentAccountCode | String | Yes | Current account code. |
| districtId | Long | Yes | FK to district (form uses District only). |
| chiefdomId | Long | No | FK to chiefdom (Upazila). |
| skPositionCount | Integer | No | Default 0. |
| ssPositionCount | Integer | No | Default 0. |
| poPositionCount | Integer | No | Default 0. |
| foPositionCount | Integer | No | Default 0. |
| tenantId | Long | — | From `TenantBaseEntity`. |
| isActive, isDeleted | boolean | — | From `BaseEntity`. |

### BranchRequestDTO (create/update)

Same as entity for business fields; `id` required only for **update**.

- **Create:** `name`, `code`, `currentAccountCode`, `districtId`, and **`chiefdomId`** (City Corporation/Upazila) required; position counts and `isActive` optional.
- **Update:** `id` required; same validations; code must be unique among other branches in the tenant.

### BranchDTO (response — create, update, get-by-id, list-by-user)

Entity fields plus:

- `districtName` — resolved from `districtId`.
- `chiefdomName` — resolved from `chiefdomId`.
- `isActive` — from entity.

### BranchResponseDTO (response — list only)

Used by **POST /branch/list**. Same branch fields as BranchDTO, but **district** and **chiefdom** are full nested objects (not just names):

- `id`, `name`, `code`, `currentAccountCode`, `skPositionCount`, `ssPositionCount`, `poPositionCount`, `foPositionCount`, `isActive`.
- **`district`** — full `DistrictDTO` (id, name, code, tenantId, users, status, countryId, updatedAt).
- **`chiefdom`** — full `ChiefdomDTO` (id, name, code, tenantId, countryId, districtName, healthFacilityCount, users, districtId, districtTenantId).

### UserBranch (entity)

- `userId`, `branchId` — assignment of a user to a branch (for AM/DM and report filters).
- Unique per (userId, branchId); tenant-scoped.

---

## 4. API Endpoints

Base path: **`/branch`**  
When using Nginx: **`/admin-service/branch`** (e.g. `http://localhost/admin-service/branch/...`).  
When running Admin Service alone: **`http://localhost:8086/branch/...`**.

All endpoints (except where noted) require:

- **Authorization:** `Authorization: Bearer <JWT>`
- **tenantId:** header `tenantId` (current tenant).
- **client:** header `client` (e.g. web/app type).

---

### 4.1 Create Branch

**Request**

- **Method/URL:** `POST /branch/create`
- **Body (JSON):** `BranchRequestDTO`

```json
  {
    "name": "Dhaka North Branch",
    "code": "BR001",
    "currentAccountCode": "ACC001",
    "districtId": 1,
    "chiefdomId": 2,
    "skPositionCount": 5,
    "ssPositionCount": 10,
    "poPositionCount": 2,
    "foPositionCount": 1,
    "isActive": true
  }
```
(Optional: include `tenantId` in body; )

**Response**

- **Status:** `201 Created`
- **Body:** `SuccessResponse` with message key `21010` and **entity** = created `BranchDTO` (includes `id`, `districtName`, `chiefdomName`).

**Validation**

- **`name`, `code`, `currentAccountCode` non-blank, `districtId` and **`chiefdomId`** (City Corporation/Upazila) required.
- **`tenantId`** 
- Code must be **unique for the tenant**; otherwise error **2108** (Branch code already exists).

---

### 4.2 Update Branch

**Request**

- **Method/URL:** `PUT /branch/update`
- **Body (JSON):** `BranchRequestDTO` **with `id`** (id comes from the body).

```json
{
  "id": 1,
  "name": "Dhaka North Branch Updated",
  "code": "BR001",
  "currentAccountCode": "ACC001",
  "districtId": 1,
  "chiefdomId": 2,
  "isActive": true
}
```
(Optional: include `tenantId`)

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21011` and **entity** = updated `BranchDTO`.

**Validation**

- Same as create (including **chiefdomId** required); code unique **excluding this branch** (tenant-scoped).  
- If branch not found for `id` in tenant → **2107** (No Branch found for this ID).

---

### 4.3 Get Branch by ID

**Request**

- **Method/URL:** `GET /branch/{id}`
- **Path:** `id` = branch ID (Long).

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21012` and **entity** = `BranchDTO` (with `districtName`, `chiefdomName`).

**Errors**

- Not found in tenant → **2107**.

---

### 4.4 List Branches (search + pagination + optional filters)

**Request**

- **Method/URL:** `POST /branch/list`  
  **Important:** Use **POST**, not GET. If you use GET, the URL `/branch/list` is matched by `GET /branch/{id}` with `id="list"`, and you will get **400 Bad Request** ("Failed to convert 'id' with value: 'list'").
- **Body (JSON):** `BranchListRequestDTO` (extends PaginateDTO: searchTerm, skip, limit, sort; plus optional **countryId**, **districtIds**, **chiefdomIds**)

```json
{
  "searchTerm": "Dhaka",
  "skip": 0,
  "limit": 10,
  "sort": {
    "updatedAt": "desc"
  },
  "countryId": 1,
  "districtIds": [10, 20],
  "chiefdomIds": [100, 101]
}
(Optional: include `tenantId` in body)
```

- **searchTerm:** Optional; validated with `Constants.SEARCH_TERM` when provided; searches **name** and **code** (case-insensitive).
- **skip, limit:** Pagination. If `limit > 0`, results are paged; otherwise unpaged.
- **tenantId:** Optional in request body; if omitted, For now we are not considering tenant id.
- **sort:** Optional; service uses `updatedAt` desc if not provided.
- **countryId** (optional): Filter branches by country — only branches whose **district** belongs to this country (via `district.countryId`) are returned.
- **districtIds** (optional): List of district IDs; only branches whose `districtId` is in this list are returned.
- **chiefdomIds** (optional): List of chiefdom (upazila) IDs; only branches whose `chiefdomId` is in this list are returned.

When **multiple filters** are provided, they are combined with **AND** (e.g. `countryId` + `districtIds` returns branches in that country **and** in those districts). Omit any filter to leave it unrestricted.

**Response shape:** List returns **BranchResponseDTO** (nested `district` and `chiefdom` objects). Get-by-id and list-by-user return **BranchDTO** (flat `districtName`, `chiefdomName`).

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21013`, **entityList** = list of **`BranchResponseDTO`** (each item has nested `district` and `chiefdom` objects), **totalCount** = total matching rows.

**Example list item (BranchResponseDTO):**

```json
{
  "id": 1,
  "skPositionCount": 1,
  "ssPositionCount": 2,
  "poPositionCount": 3,
  "foPositionCount": 4,
  "name": "Dhaka Branch",
  "code": "12890",
  "currentAccountCode": "afjkdklajk",
  "district": {
    "id": 452,
    "name": "Dhaka",
    "code": "BD13",
    "tenantId": 1013,
    "users": null,
    "status": null,
    "countryId": 2,
    "updatedAt": "2026-02-05T10:14:28+05:30"
  },
  "chiefdom": {
    "id": 499,
    "name": "Dohar Upazila",
    "code": null,
    "tenantId": 1014,
    "countryId": 2,
    "districtName": "Dhaka",
    "healthFacilityCount": null,
    "users": null,
    "districtId": null,
    "districtTenantId": null
  },
  "isActive": true
}
```

---

### 4.5 List Branches by Current User (AM/DM dropdowns / report filters)

**Request**

- **Method/URL:** `GET /branch/list-by-user`
- **Headers:** Same (JWT + tenantId + client). No body.

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21014`, **entityList** = list of `BranchDTO` assigned to the current user in the current tenant, **totalCount** = size of list.

**Behaviour**

- Uses `UserBranch` to resolve branch IDs for the current user, then returns those branches. If user/tenant context is missing, returns an empty list.

---

### 4.6 List Branches by Region Filters

**Request**

- **Method/URL:** `POST /branch/list-by-region-filters`
- **Body (JSON):** `BranchByRegionRequest` with one or more of `districtIds`, `chiefdomIds`, `unionIds`.

```json
{
  "districtIds": [1],
  "chiefdomIds": [1],
  "unionIds": [2, 3]
}
```

- **Validation:** At least one of `districtIds`, `chiefdomIds`, or `unionIds` must be provided. Each list supports up to 500 IDs.

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21016`, **entityList** = list of **`BranchResponseDTO`**, **totalCount** = size of list.

**Behaviour**

- If `unionIds` are present, unions (villages) are resolved to chiefdoms and those chiefdoms are used for filtering.
- If only `districtIds` and/or `chiefdomIds` are present, those are used directly.
- If all three are present (`districtIds`, `chiefdomIds`, `unionIds`), **unionIds take precedence**; district/chiefdom lists are ignored and filtering uses union-resolved chiefdoms.

**Deprecated backward-compatible alias**

- `POST /branch/list-by-unions` is kept as an alias and delegates to `/branch/list-by-region-filters`.

---

### 4.7 Delete Branch (soft delete)

**Request**

- **Method/URL:** `DELETE /branch/{id}`
- **Path:** `id` = branch ID (Long).

**Response**

- **Status:** `200 OK`
- **Body:** `SuccessResponse` with message key `21015` (no entity).

**Behaviour**

- Sets `isDeleted = true` and `isActive = false`. If branch not found in tenant → **2107**.

---

## 5. How to Test All Branch APIs

### 5.1 Prerequisites

1. **Admin Service** running (e.g. `http://localhost:8086` or via Nginx at `http://localhost/admin-service`).
2. **Auth:** Obtain a valid JWT (e.g. login via auth-service) and the **tenantId** for the logged-in user.
3. **Data:** At least one **District** and optionally one **Chiefdom** (Upazila) for create/update payloads.

### 5.2 Get JWT and tenantId

- Login (e.g. `POST /auth-service/session`) and capture the JWT from the response or cookie.
- Get the selected **tenantId** (e.g. from login response or user context). Use this in the `tenantId` header for Admin Service.

### 5.3 cURL Examples

Replace:

- `BASE_URL` → `http://localhost:8086` (or `http://localhost` if using Nginx).
- `ADMIN_BRANCH` → `$BASE_URL/branch` (or `$BASE_URL/admin-service/branch`).
- `JWT_TOKEN` → your Bearer token.
- `TENANT_ID` → e.g. `1`.

**1) Create Branch**

```bash
curl -X POST "${ADMIN_BRANCH}/create" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web" \
  -d '{
    "name": "Test Branch",
    "code": "BR001",
    "currentAccountCode": "ACC001",
    "districtId": 1,
    "chiefdomId": 1,
    "isActive": true
  }'
```

**2) Update Branch** (use `id` from create response)

```bash
curl -X PUT "${ADMIN_BRANCH}/update" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web" \
  -d '{
    "id": 1,
    "name": "Test Branch Updated",
    "code": "BR001",
    "currentAccountCode": "ACC001",
    "districtId": 1,
    "chiefdomId": 1,
    "isActive": true
  }'
```

**3) Get Branch by ID**

```bash
curl -X GET "${ADMIN_BRANCH}/1" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web"
```

**4) List Branches (search + pagination + filters)** — body is `BranchListRequestDTO` (searchTerm, skip, limit, sort; optional countryId, districtIds, chiefdomIds).

```bash
curl -X POST "${ADMIN_BRANCH}/list" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web" \
  -d '{
    "searchTerm": "Test",
    "skip": 0,
    "limit": 10,
    "tenantId": 1
  }'
```

**4b) List Branches with filters** (e.g. by country and districts):

```bash
curl -X POST "${ADMIN_BRANCH}/list" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web" \
  -d '{
    "skip": 0,
    "limit": 20,
    "tenantId": 1,
    "countryId": 1,
    "districtIds": [10, 20],
    "chiefdomIds": [100]
  }'
```

**5) List Branches by Current User**

```bash
curl -X GET "${ADMIN_BRANCH}/list-by-user" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web"
```

**5b) List Branches by Region Filters**

```bash
curl -X POST "${ADMIN_BRANCH}/list-by-region-filters" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web" \
  -d '{"districtIds": [1], "chiefdomIds": [1], "unionIds": [2, 3]}'
```

**6) Delete Branch**

```bash
curl -X DELETE "${ADMIN_BRANCH}/1" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "tenantId: ${TENANT_ID}" \
  -H "client: web"
```

### 5.4 Postman / Insomnia

1. Create an environment with variables: `baseUrl`, `jwt`, `tenantId`.
2. Add a request for each endpoint above; set method, URL, and body as in the cURL examples.
3. For **Auth**, use type **Bearer Token** and value `{{jwt}}`, or add header: `Authorization: Bearer {{jwt}}`.
4. Add headers: `tenantId: {{tenantId}}`, `client: web` (or your app client).
5. For **list**: set method to **POST** (not GET), URL to `{{baseUrl}}/branch/list`, Body → raw → JSON with `BranchListRequestDTO` fields: `searchTerm`, `skip`, `limit`, `sort`. Optional filters: `countryId` (number), `districtIds` (array of numbers), `chiefdomIds` (array of numbers).

### 5.5 Unit Tests (Admin Service)

- **BranchServiceTest** — service layer: create, update, getById, list, listByUser, delete and validation/conflict/not-found cases.
- **BranchControllerTest** — controller layer: all endpoints with mocked service.

Run only Branch-related tests:

```bash
cd spice-service/admin-service
mvn test -Dtest=BranchServiceTest,BranchControllerTest
```

Run all admin-service tests:

```bash
mvn test
```

---

## 6. Error Codes (Branch)

Branch error codes are defined in `message/ErrorCode.java` (2107, 2108) and message text in `error_messages.properties`:

| Code | Enum | Type | Message (example) |
|------|------|------|-------------------|
| 2107 | BRANCH_NOT_FOUND | DataNotFoundException | No Branch found for this ID - {0} |
| 2108 | BRANCH_CODE_DUPLICATE | DataConflictException | Branch code already exists: {0} |
| 1003 | — | BadRequestException | Request / required field validation |
| 1001 | — | BadRequestException | Tenant context required (e.g. create when tenant missing) |

---

## 7. Success Codes (Branch)

Success codes are in `message/SuccessCode.java`; message text is in `success_messages.properties`. All keys below are defined there.

| Code | Key | Message |
|------|-----|---------|
| 21010 | BRANCH_SAVE | Branch created successfully. |
| 21011 | BRANCH_UPDATE | Branch updated successfully. |
| 21012 | GET_BRANCH | Branch fetched successfully. |
| 21013 | GET_BRANCH_LIST | Branch list fetched successfully. |
| 21014 | GET_BRANCH_LIST_BY_USER | Branches assigned to user fetched successfully. |
| 21015 | BRANCH_DELETE | Branch deleted successfully. |
| 21016 | GET_BRANCH_LIST_BY_REGIONS | Branches fetched for selected regions successfully. |

---

## 8. Quick Reference

| Action | Method | URL | Body                                                                             |
|--------|--------|-----|----------------------------------------------------------------------------------|
| Create | POST | `/branch/create` | BranchRequestDTO (no id)                                                         |
| Update | PUT | `/branch/update` | BranchRequestDTO (Id)                                                            |
| Get by ID | GET | `/branch/{id}` | —                                                                                |
| List (search + pagination + filters) | POST | `/branch/list` | BranchListRequestDTO (optional: countryId, districtIds, chiefdomIds) → **entityList**: BranchResponseDTO (nested district, chiefdom) |
| List by current user | GET | `/branch/list-by-user` | —                                                                                |
| List by region filters | POST | `/branch/list-by-region-filters` | BranchByRegionRequest (districtIds/chiefdomIds/unionIds) → **entityList**: BranchResponseDTO |
| List by unions (deprecated alias) | POST | `/branch/list-by-unions` | BranchByRegionRequest (unionIds supported) → **entityList**: BranchResponseDTO |
| Delete | DELETE | `/branch/{id}` | —                                                                                |

All require **Authorization**, **tenantId**, and **client** headers. For list, tenant can be in the request body (`tenantId`) or from auth context.

**Troubleshooting**

- **400 "Failed to convert 'id' with value: 'list'"** on `/branch/list` → You are using **GET** instead of **POST**. The list endpoint is **POST /branch/list** with a JSON body. In Postman: set method to **POST**, URL to `http://localhost:8086/branch/list`, add the JSON body under Body → raw → JSON.
