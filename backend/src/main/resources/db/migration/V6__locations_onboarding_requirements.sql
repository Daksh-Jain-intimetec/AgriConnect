-- Locations, farmer onboarding and centre crop requirements.
-- 1. State -> district -> village picklists used by every address in the system.
-- 2. Farmer codes (KIS-00001) and centre codes (INPC00001) from a shared, race-free sequence table.
-- 3. Mobile number verification by one-time password, land documents and land verification.
-- 4. Crop requirements that centres publish to farmers.

-- ---------------------------------------------------------------- locations
CREATE TABLE states (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(80) NOT NULL,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_states_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE districts (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    state_id   BIGINT      NOT NULL,
    name       VARCHAR(80) NOT NULL,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_districts_name UNIQUE (state_id, name),
    CONSTRAINT fk_districts_state FOREIGN KEY (state_id) REFERENCES states (id)
) ENGINE = InnoDB;

CREATE TABLE villages (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    district_id BIGINT       NOT NULL,
    name        VARCHAR(120) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_villages_name UNIQUE (district_id, name),
    CONSTRAINT fk_villages_district FOREIGN KEY (district_id) REFERENCES districts (id)
) ENGINE = InnoDB;

-- States, union territories and districts. Villages are added by admins per district (single or bulk).
INSERT INTO states (name, active, created_at, updated_at) VALUES
    ('Andaman and Nicobar Islands', TRUE, NOW(6), NOW(6)),
    ('Andhra Pradesh', TRUE, NOW(6), NOW(6)),
    ('Arunachal Pradesh', TRUE, NOW(6), NOW(6)),
    ('Assam', TRUE, NOW(6), NOW(6)),
    ('Bihar', TRUE, NOW(6), NOW(6)),
    ('Chandigarh', TRUE, NOW(6), NOW(6)),
    ('Chhattisgarh', TRUE, NOW(6), NOW(6)),
    ('Dadra and Nagar Haveli and Daman and Diu', TRUE, NOW(6), NOW(6)),
    ('Delhi', TRUE, NOW(6), NOW(6)),
    ('Goa', TRUE, NOW(6), NOW(6)),
    ('Gujarat', TRUE, NOW(6), NOW(6)),
    ('Haryana', TRUE, NOW(6), NOW(6)),
    ('Himachal Pradesh', TRUE, NOW(6), NOW(6)),
    ('Jammu and Kashmir', TRUE, NOW(6), NOW(6)),
    ('Jharkhand', TRUE, NOW(6), NOW(6)),
    ('Karnataka', TRUE, NOW(6), NOW(6)),
    ('Kerala', TRUE, NOW(6), NOW(6)),
    ('Ladakh', TRUE, NOW(6), NOW(6)),
    ('Lakshadweep', TRUE, NOW(6), NOW(6)),
    ('Madhya Pradesh', TRUE, NOW(6), NOW(6)),
    ('Maharashtra', TRUE, NOW(6), NOW(6)),
    ('Manipur', TRUE, NOW(6), NOW(6)),
    ('Meghalaya', TRUE, NOW(6), NOW(6)),
    ('Mizoram', TRUE, NOW(6), NOW(6)),
    ('Nagaland', TRUE, NOW(6), NOW(6)),
    ('Odisha', TRUE, NOW(6), NOW(6)),
    ('Puducherry', TRUE, NOW(6), NOW(6)),
    ('Punjab', TRUE, NOW(6), NOW(6)),
    ('Rajasthan', TRUE, NOW(6), NOW(6)),
    ('Sikkim', TRUE, NOW(6), NOW(6)),
    ('Tamil Nadu', TRUE, NOW(6), NOW(6)),
    ('Telangana', TRUE, NOW(6), NOW(6)),
    ('Tripura', TRUE, NOW(6), NOW(6)),
    ('Uttar Pradesh', TRUE, NOW(6), NOW(6)),
    ('Uttarakhand', TRUE, NOW(6), NOW(6)),
    ('West Bengal', TRUE, NOW(6), NOW(6));

INSERT INTO districts (state_id, name, active, created_at, updated_at)
SELECT id, 'Nicobar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andaman and Nicobar Islands'
UNION ALL SELECT id, 'North and Middle Andaman', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andaman and Nicobar Islands'
UNION ALL SELECT id, 'South Andaman', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andaman and Nicobar Islands'
UNION ALL SELECT id, 'Anantapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Chittoor', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'East Godavari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Guntur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Krishna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Kurnool', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Nellore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Prakasam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Srikakulam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Visakhapatnam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Vizianagaram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'West Godavari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'YSR Kadapa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Andhra Pradesh'
UNION ALL SELECT id, 'Anjaw', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Changlang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Dibang Valley', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'East Kameng', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'East Siang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Kra Daadi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Kurung Kumey', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Lohit', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Longding', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Lower Dibang Valley', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Lower Siang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Lower Subansiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Namsai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Papum Pare', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Siang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Tawang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Tirap', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Upper Siang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Upper Subansiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'West Kameng', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'West Siang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Arunachal Pradesh'
UNION ALL SELECT id, 'Baksa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Barpeta', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Biswanath', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Bongaigaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Cachar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Charaideo', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Chirang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Darrang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Dhemaji', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Dhubri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Dibrugarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Dima Hasao', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Goalpara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Golaghat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Hailakandi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Hojai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Jorhat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Kamrup', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Kamrup Metropolitan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Karbi Anglong', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Karimganj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Kokrajhar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Lakhimpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Majuli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Morigaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Nagaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Nalbari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Sivasagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Sonitpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'South Salmara-Mankachar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Tinsukia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Udalguri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'West Karbi Anglong', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Assam'
UNION ALL SELECT id, 'Araria', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Arwal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Aurangabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Banka', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Begusarai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Bhagalpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Bhojpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Buxar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Darbhanga', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'East Champaran (Motihari)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Gaya', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Gopalganj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Jamui', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Jehanabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Kaimur (Bhabua)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Katihar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Khagaria', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Kishanganj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Lakhisarai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Madhepura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Madhubani', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Munger (Monghyr)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Muzaffarpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Nalanda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Nawada', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Patna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Purnia (Purnea)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Rohtas', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Saharsa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Samastipur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Saran', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Sheikhpura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Sheohar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Sitamarhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Siwan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Supaul', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Vaishali', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'West Champaran', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Bihar'
UNION ALL SELECT id, 'Chandigarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chandigarh'
UNION ALL SELECT id, 'Balod', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Baloda Bazar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Balrampur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Bastar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Bemetara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Bijapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Bilaspur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Dantewada (South Bastar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Dhamtari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Durg', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Gariyaband', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Janjgir-Champa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Jashpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Kabirdham (Kawardha)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Kanker (North Bastar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Kondagaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Korba', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Korea (Koriya)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Mahasamund', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Mungeli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Narayanpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Raigarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Raipur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Rajnandgaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Sukma', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Surajpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Surguja', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Chhattisgarh'
UNION ALL SELECT id, 'Dadra & Nagar Haveli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Dadra and Nagar Haveli and Daman and Diu'
UNION ALL SELECT id, 'Daman', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Dadra and Nagar Haveli and Daman and Diu'
UNION ALL SELECT id, 'Diu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Dadra and Nagar Haveli and Daman and Diu'
UNION ALL SELECT id, 'Central Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'East Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'New Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'North Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'North East  Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'North West  Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'Shahdara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'South Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'South East Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'South West  Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'West Delhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Delhi'
UNION ALL SELECT id, 'North Goa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Goa'
UNION ALL SELECT id, 'South Goa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Goa'
UNION ALL SELECT id, 'Ahmedabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Amreli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Anand', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Aravalli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Banaskantha (Palanpur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Bharuch', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Bhavnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Botad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Chhota Udepur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Dahod', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Dangs (Ahwa)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Devbhoomi Dwarka', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Gandhinagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Gir Somnath', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Jamnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Junagadh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Kachchh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Kheda (Nadiad)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Mahisagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Mehsana', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Morbi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Narmada (Rajpipla)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Navsari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Panchmahal (Godhra)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Patan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Porbandar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Rajkot', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Sabarkantha (Himmatnagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Surat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Surendranagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Tapi (Vyara)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Vadodara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Valsad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Gujarat'
UNION ALL SELECT id, 'Ambala', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Bhiwani', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Charkhi Dadri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Faridabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Fatehabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Gurgaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Hisar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Jhajjar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Jind', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Kaithal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Karnal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Kurukshetra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Mahendragarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Mewat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Palwal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Panchkula', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Panipat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Rewari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Rohtak', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Sirsa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Sonipat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Yamunanagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Haryana'
UNION ALL SELECT id, 'Bilaspur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Chamba', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Hamirpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Kangra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Kinnaur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Kullu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Lahaul &amp; Spiti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Mandi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Shimla', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Sirmaur (Sirmour)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Solan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Una', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Himachal Pradesh'
UNION ALL SELECT id, 'Anantnag', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Bandipore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Baramulla', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Budgam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Doda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Ganderbal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Jammu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Kathua', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Kishtwar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Kulgam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Kupwara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Poonch', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Pulwama', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Rajouri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Ramban', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Reasi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Samba', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Shopian', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Srinagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Udhampur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jammu and Kashmir'
UNION ALL SELECT id, 'Bokaro', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Chatra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Deoghar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Dhanbad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Dumka', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'East Singhbhum', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Garhwa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Giridih', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Godda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Gumla', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Hazaribag', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Jamtara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Khunti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Koderma', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Latehar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Lohardaga', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Pakur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Palamu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Ramgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Ranchi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Sahibganj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Seraikela-Kharsawan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Simdega', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'West Singhbhum', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Jharkhand'
UNION ALL SELECT id, 'Bagalkot', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Ballari (Bellary)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Belagavi (Belgaum)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Bengaluru (Bangalore) Rural', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Bengaluru (Bangalore) Urban', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Bidar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Chamarajanagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Chikballapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Chikkamagaluru (Chikmagalur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Chitradurga', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Dakshina Kannada', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Davangere', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Dharwad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Gadag', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Hassan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Haveri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Kalaburagi (Gulbarga)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Kodagu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Kolar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Koppal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Mandya', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Mysuru (Mysore)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Raichur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Ramanagara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Shivamogga (Shimoga)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Tumakuru (Tumkur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Udupi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Uttara Kannada (Karwar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Vijayapura (Bijapur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Yadgir', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Karnataka'
UNION ALL SELECT id, 'Alappuzha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Ernakulam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Idukki', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kannur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kasaragod', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kollam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kottayam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kozhikode', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Malappuram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Palakkad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Pathanamthitta', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Thiruvananthapuram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Thrissur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Wayanad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Kerala'
UNION ALL SELECT id, 'Kargil', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Ladakh'
UNION ALL SELECT id, 'Leh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Ladakh'
UNION ALL SELECT id, 'Agatti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Amini', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Androth', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Bithra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Chethlath', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Kadmath', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Kalpeni', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Kavaratti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Kilthan', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Minicoy', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Lakshadweep'
UNION ALL SELECT id, 'Agar Malwa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Alirajpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Anuppur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Ashoknagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Balaghat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Barwani', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Betul', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Bhind', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Bhopal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Burhanpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Chhatarpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Chhindwara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Damoh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Datia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Dewas', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Dhar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Dindori', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Guna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Gwalior', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Harda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Hoshangabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Indore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Jabalpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Jhabua', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Katni', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Khandwa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Khargone', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Mandla', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Mandsaur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Morena', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Narsinghpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Neemuch', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Panna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Raisen', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Rajgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Ratlam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Rewa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Sagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Satna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Sehore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Seoni', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Shahdol', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Shajapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Sheopur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Shivpuri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Sidhi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Singrauli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Tikamgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Ujjain', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Umaria', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Vidisha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Madhya Pradesh'
UNION ALL SELECT id, 'Ahmednagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Akola', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Amravati', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Aurangabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Beed', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Bhandara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Buldhana', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Chandrapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Dhule', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Gadchiroli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Gondia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Hingoli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Jalgaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Jalna', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Kolhapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Latur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Mumbai City', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Mumbai Suburban', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Nagpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Nanded', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Nandurbar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Nashik', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Osmanabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Palghar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Parbhani', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Pune', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Raigad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Ratnagiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Sangli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Satara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Sindhudurg', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Solapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Thane', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Wardha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Washim', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Yavatmal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Maharashtra'
UNION ALL SELECT id, 'Bishnupur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Chandel', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Churachandpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Imphal East', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Imphal West', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Jiribam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Kakching', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Kamjong', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Kangpokpi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Noney', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Pherzawl', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Senapati', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Tamenglong', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Tengnoupal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Thoubal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'Ukhrul', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Manipur'
UNION ALL SELECT id, 'East Garo Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'East Jaintia Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'East Khasi Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'North Garo Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'Ri Bhoi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'South Garo Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'South West Garo Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'South West Khasi Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'West Garo Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'West Jaintia Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'West Khasi Hills', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Meghalaya'
UNION ALL SELECT id, 'Aizawl', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Champhai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Kolasib', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Lawngtlai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Lunglei', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Mamit', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Saiha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Serchhip', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Mizoram'
UNION ALL SELECT id, 'Dimapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Kiphire', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Kohima', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Longleng', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Mokokchung', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Mon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Peren', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Phek', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Tuensang', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Wokha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Zunheboto', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Nagaland'
UNION ALL SELECT id, 'Angul', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Balangir', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Balasore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Bargarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Bhadrak', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Boudh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Cuttack', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Deogarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Dhenkanal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Gajapati', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Ganjam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Jagatsinghapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Jajpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Jharsuguda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Kalahandi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Kandhamal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Kendrapara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Kendujhar (Keonjhar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Khordha', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Koraput', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Malkangiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Mayurbhanj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Nabarangpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Nayagarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Nuapada', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Puri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Rayagada', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Sambalpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Sonepur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Sundargarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Odisha'
UNION ALL SELECT id, 'Karaikal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Puducherry'
UNION ALL SELECT id, 'Mahe', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Puducherry'
UNION ALL SELECT id, 'Pondicherry', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Puducherry'
UNION ALL SELECT id, 'Yanam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Puducherry'
UNION ALL SELECT id, 'Amritsar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Barnala', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Bathinda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Faridkot', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Fatehgarh Sahib', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Fazilka', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Ferozepur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Gurdaspur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Hoshiarpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Jalandhar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Kapurthala', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Ludhiana', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Mansa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Moga', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Muktsar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Nawanshahr (Shahid Bhagat Singh Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Pathankot', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Patiala', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Rupnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Sahibzada Ajit Singh Nagar (Mohali)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Sangrur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Tarn Taran', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Punjab'
UNION ALL SELECT id, 'Ajmer', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Alwar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Banswara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Baran', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Barmer', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Bharatpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Bhilwara', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Bikaner', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Bundi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Chittorgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Churu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Dausa', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Dholpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Dungarpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Hanumangarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jaipur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jaisalmer', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jalore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jhalawar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jhunjhunu', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Jodhpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Karauli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Kota', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Nagaur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Pali', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Pratapgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Rajsamand', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Sawai Madhopur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Sikar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Sirohi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Sri Ganganagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Tonk', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'Udaipur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Rajasthan'
UNION ALL SELECT id, 'East Sikkim', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Sikkim'
UNION ALL SELECT id, 'North Sikkim', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Sikkim'
UNION ALL SELECT id, 'South Sikkim', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Sikkim'
UNION ALL SELECT id, 'West Sikkim', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Sikkim'
UNION ALL SELECT id, 'Ariyalur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Chennai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Coimbatore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Cuddalore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Dharmapuri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Dindigul', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Erode', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Kanchipuram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Kanyakumari', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Karur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Krishnagiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Madurai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Nagapattinam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Namakkal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Nilgiris', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Perambalur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Pudukkottai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Ramanathapuram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Salem', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Sivaganga', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Thanjavur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Theni', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Thoothukudi (Tuticorin)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tiruchirappalli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tirunelveli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tiruppur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tiruvallur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tiruvannamalai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Tiruvarur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Vellore', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Viluppuram', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Virudhunagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tamil Nadu'
UNION ALL SELECT id, 'Adilabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Bhadradri Kothagudem', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Hyderabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Jagtial', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Jangaon', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Jayashankar Bhoopalpally', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Jogulamba Gadwal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Kamareddy', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Karimnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Khammam', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Komaram Bheem Asifabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Mahabubabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Mahabubnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Mancherial', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Medak', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Medchal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Nagarkurnool', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Nalgonda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Nirmal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Nizamabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Peddapalli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Rajanna Sircilla', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Rangareddy', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Sangareddy', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Siddipet', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Suryapet', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Vikarabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Wanaparthy', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Warangal (Rural)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Warangal (Urban)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Yadadri Bhuvanagiri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Telangana'
UNION ALL SELECT id, 'Dhalai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'Gomati', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'Khowai', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'North Tripura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'Sepahijala', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'South Tripura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'Unakoti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'West Tripura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Tripura'
UNION ALL SELECT id, 'Agra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Aligarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Allahabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Ambedkar Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Amethi (Chatrapati Sahuji Mahraj Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Amroha (J.P. Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Auraiya', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Azamgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Baghpat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Bahraich', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Ballia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Balrampur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Banda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Barabanki', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Bareilly', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Basti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Bhadohi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Bijnor', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Budaun', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Bulandshahr', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Chandauli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Chitrakoot', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Deoria', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Etah', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Etawah', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Faizabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Farrukhabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Fatehpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Firozabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Gautam Buddha Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Ghaziabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Ghazipur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Gonda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Gorakhpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Hamirpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Hapur (Panchsheel Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Hardoi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Hathras', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Jalaun', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Jaunpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Jhansi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kannauj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kanpur Dehat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kanpur Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kanshiram Nagar (Kasganj)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kaushambi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Kushinagar (Padrauna)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Lakhimpur - Kheri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Lalitpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Lucknow', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Maharajganj', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Mahoba', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Mainpuri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Mathura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Mau', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Meerut', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Mirzapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Moradabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Muzaffarnagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Pilibhit', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Pratapgarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'RaeBareli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Rampur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Saharanpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Sambhal (Bhim Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Sant Kabir Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Shahjahanpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Shamali (Prabuddh Nagar)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Shravasti', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Siddharth Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Sitapur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Sonbhadra', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Sultanpur', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Unnao', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Varanasi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttar Pradesh'
UNION ALL SELECT id, 'Almora', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Bageshwar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Chamoli', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Champawat', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Dehradun', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Haridwar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Nainital', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Pauri Garhwal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Pithoragarh', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Rudraprayag', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Tehri Garhwal', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Udham Singh Nagar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Uttarkashi', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'Uttarakhand'
UNION ALL SELECT id, 'Alipurduar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Bankura', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Birbhum', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Burdwan (Bardhaman)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Cooch Behar', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Dakshin Dinajpur (South Dinajpur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Darjeeling', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Hooghly', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Howrah', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Jalpaiguri', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Kalimpong', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Kolkata', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Malda', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Murshidabad', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Nadia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'North 24 Parganas', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Paschim Medinipur (West Medinipur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Purba Medinipur (East Medinipur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Purulia', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'South 24 Parganas', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal'
UNION ALL SELECT id, 'Uttar Dinajpur (North Dinajpur)', TRUE, NOW(6), NOW(6) FROM states WHERE name = 'West Bengal';

-- Free-text districts already stored that match no seeded district are kept under an inactive placeholder
-- state, so nothing is lost. Admins move those records to a real district from the user or centre screens.
INSERT INTO states (name, active, created_at, updated_at) VALUES ('Unmapped (please update)', FALSE, NOW(6), NOW(6));

INSERT INTO districts (state_id, name, active, created_at, updated_at)
SELECT (SELECT id FROM states WHERE name = 'Unmapped (please update)'), src.name, FALSE, NOW(6), NOW(6)
FROM (SELECT DISTINCT TRIM(district) AS name FROM farmer_profiles
      UNION SELECT DISTINCT TRIM(district) FROM procurement_centres) src
WHERE NOT EXISTS (SELECT 1 FROM districts d WHERE LOWER(d.name) = LOWER(src.name));

-- First seeded district with the name wins when two states share a district name.
CREATE TEMPORARY TABLE district_lookup AS
SELECT LOWER(name) AS lname, MIN(id) AS id FROM districts GROUP BY LOWER(name);

-- ---------------------------------------------------------------- code sequences
CREATE TABLE code_sequences (
    name       VARCHAR(30) NOT NULL PRIMARY KEY,
    next_value BIGINT      NOT NULL
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- farmer profiles
ALTER TABLE farmer_profiles
    ADD COLUMN farmer_code        VARCHAR(20) NULL AFTER user_id,
    ADD COLUMN state_id           BIGINT      NULL AFTER farmer_code,
    ADD COLUMN district_id        BIGINT      NULL AFTER state_id,
    ADD COLUMN village_id         BIGINT      NULL AFTER district_id,
    ADD COLUMN mobile_verified_at DATETIME(6) NULL AFTER verification_status;

UPDATE farmer_profiles fp
    JOIN district_lookup dl ON dl.lname = LOWER(TRIM(fp.district))
    JOIN districts d ON d.id = dl.id
SET fp.district_id = d.id, fp.state_id = d.state_id;

INSERT IGNORE INTO villages (district_id, name, active, created_at, updated_at)
SELECT DISTINCT district_id, TRIM(village), TRUE, NOW(6), NOW(6)
FROM farmer_profiles WHERE village IS NOT NULL AND TRIM(village) <> '';

UPDATE farmer_profiles fp
    JOIN villages v ON v.district_id = fp.district_id AND v.name = TRIM(fp.village)
SET fp.village_id = v.id;

UPDATE farmer_profiles SET farmer_code = CONCAT('KIS-', LPAD(id, 5, '0'));

INSERT INTO code_sequences (name, next_value) SELECT 'FARMER', COALESCE(MAX(id), 0) + 1 FROM farmer_profiles;

-- Land records sit in the farmer's district; their village text becomes a picklist village there.
ALTER TABLE land_records
    ADD COLUMN state_id         BIGINT       NULL AFTER survey_number,
    ADD COLUMN district_id      BIGINT       NULL AFTER state_id,
    ADD COLUMN village_id       BIGINT       NULL AFTER district_id,
    ADD COLUMN address          VARCHAR(300) NULL AFTER village_id,
    ADD COLUMN rejection_reason VARCHAR(300) NULL AFTER verification_status,
    ADD COLUMN reviewed_by      BIGINT       NULL AFTER rejection_reason,
    ADD COLUMN reviewed_at      DATETIME(6)  NULL AFTER reviewed_by,
    ADD COLUMN submitted_at     DATETIME(6)  NULL AFTER reviewed_at,
    ADD COLUMN updated_at       DATETIME(6)  NULL AFTER created_at,
    ADD COLUMN version          BIGINT       NOT NULL DEFAULT 0 AFTER updated_at;

UPDATE land_records lr JOIN farmer_profiles fp ON fp.id = lr.farmer_id
SET lr.state_id = fp.state_id, lr.district_id = fp.district_id;

INSERT IGNORE INTO villages (district_id, name, active, created_at, updated_at)
SELECT DISTINCT district_id, TRIM(village), TRUE, NOW(6), NOW(6) FROM land_records;

UPDATE land_records lr
    JOIN villages v ON v.district_id = lr.district_id AND v.name = TRIM(lr.village)
SET lr.village_id = v.id;

UPDATE land_records SET updated_at = created_at, submitted_at = created_at;

ALTER TABLE land_records
    DROP INDEX uk_land_survey,
    DROP COLUMN village,
    MODIFY state_id     BIGINT      NOT NULL,
    MODIFY district_id  BIGINT      NOT NULL,
    MODIFY village_id   BIGINT      NOT NULL,
    MODIFY updated_at   DATETIME(6) NOT NULL,
    MODIFY submitted_at DATETIME(6) NOT NULL,
    ADD CONSTRAINT fk_land_state FOREIGN KEY (state_id) REFERENCES states (id),
    ADD CONSTRAINT fk_land_district FOREIGN KEY (district_id) REFERENCES districts (id),
    ADD CONSTRAINT fk_land_village FOREIGN KEY (village_id) REFERENCES villages (id),
    ADD CONSTRAINT fk_land_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id),
    ADD INDEX ix_land_survey (farmer_id, survey_number, village_id),
    ADD INDEX ix_land_review (verification_status, active, submitted_at);

ALTER TABLE farmer_profiles
    DROP COLUMN village,
    DROP COLUMN district,
    DROP COLUMN state,
    MODIFY farmer_code VARCHAR(20) NOT NULL,
    MODIFY state_id    BIGINT      NOT NULL,
    MODIFY district_id BIGINT      NOT NULL,
    ADD CONSTRAINT uk_farmer_code UNIQUE (farmer_code),
    ADD CONSTRAINT fk_farmer_state FOREIGN KEY (state_id) REFERENCES states (id),
    ADD CONSTRAINT fk_farmer_district FOREIGN KEY (district_id) REFERENCES districts (id),
    ADD CONSTRAINT fk_farmer_village FOREIGN KEY (village_id) REFERENCES villages (id),
    ADD INDEX ix_farmer_district (district_id);

-- ---------------------------------------------------------------- centres
ALTER TABLE procurement_centres
    ADD COLUMN state_id    BIGINT NULL AFTER name,
    ADD COLUMN district_id BIGINT NULL AFTER state_id,
    ADD COLUMN village_id  BIGINT NULL AFTER district_id,
    RENAME COLUMN location TO address;

UPDATE procurement_centres pc
    JOIN district_lookup dl ON dl.lname = LOWER(TRIM(pc.district))
    JOIN districts d ON d.id = dl.id
SET pc.district_id = d.id, pc.state_id = d.state_id;

-- Centre codes are now issued by the system. Existing centres are renumbered by id.
UPDATE procurement_centres SET code = CONCAT('INPC', LPAD(id, 5, '0'));

INSERT INTO code_sequences (name, next_value) SELECT 'CENTRE', COALESCE(MAX(id), 0) + 1 FROM procurement_centres;

ALTER TABLE procurement_centres
    DROP INDEX ix_centres_district,
    DROP COLUMN district,
    MODIFY state_id    BIGINT NOT NULL,
    MODIFY district_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_centre_state FOREIGN KEY (state_id) REFERENCES states (id),
    ADD CONSTRAINT fk_centre_district FOREIGN KEY (district_id) REFERENCES districts (id),
    ADD CONSTRAINT fk_centre_village FOREIGN KEY (village_id) REFERENCES villages (id),
    ADD INDEX ix_centres_district (district_id, active);

DROP TEMPORARY TABLE district_lookup;

-- ---------------------------------------------------------------- one-time passwords
-- Only a keyed hash of the code is stored. A challenge is used once, expires, and allows a few attempts.
CREATE TABLE otp_challenges (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    purpose     VARCHAR(30) NOT NULL,
    mobile      VARCHAR(15) NOT NULL,
    code_hash   CHAR(64)    NOT NULL,
    attempts    INT         NOT NULL DEFAULT 0,
    expires_at  DATETIME(6) NOT NULL,
    consumed_at DATETIME(6) NULL,
    created_at  DATETIME(6) NOT NULL,
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_otp_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_otp_purpose CHECK (purpose IN ('MOBILE_VERIFICATION')),
    CONSTRAINT ck_otp_attempts CHECK (attempts >= 0),
    INDEX ix_otp_user (user_id, purpose, created_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- land documents
-- Files live on disk under the configured upload folder; the database keeps their metadata and checksum.
CREATE TABLE land_record_documents (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    land_record_id BIGINT       NOT NULL,
    original_name  VARCHAR(200) NOT NULL,
    content_type   VARCHAR(60)  NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    storage_key    VARCHAR(100) NOT NULL,
    sha256         CHAR(64)     NOT NULL,
    uploaded_by    BIGINT       NOT NULL,
    uploaded_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_land_doc_key UNIQUE (storage_key),
    CONSTRAINT fk_land_doc_record FOREIGN KEY (land_record_id) REFERENCES land_records (id),
    CONSTRAINT fk_land_doc_user FOREIGN KEY (uploaded_by) REFERENCES users (id),
    CONSTRAINT ck_land_doc_type CHECK (content_type IN ('application/pdf', 'image/jpeg', 'image/png')),
    CONSTRAINT ck_land_doc_size CHECK (size_bytes > 0),
    INDEX ix_land_doc_record (land_record_id, uploaded_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- crop requirements
CREATE TABLE crop_requirements (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    centre_id        BIGINT        NOT NULL,
    crop_id          BIGINT        NOT NULL,
    quantity         DECIMAL(12,2) NULL,
    needed_from      DATE          NOT NULL,
    needed_to        DATE          NOT NULL,
    note             VARCHAR(300)  NULL,
    status           VARCHAR(10)   NOT NULL,
    farmers_notified INT           NOT NULL DEFAULT 0,
    created_by       BIGINT        NOT NULL,
    created_at       DATETIME(6)   NOT NULL,
    closed_by        BIGINT        NULL,
    closed_at        DATETIME(6)   NULL,
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_req_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_req_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT fk_req_creator FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_req_closer FOREIGN KEY (closed_by) REFERENCES users (id),
    CONSTRAINT ck_req_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT ck_req_dates CHECK (needed_to >= needed_from),
    CONSTRAINT ck_req_quantity CHECK (quantity IS NULL OR quantity > 0),
    INDEX ix_req_centre (centre_id, status, needed_to),
    INDEX ix_req_crop (crop_id, status, needed_to)
) ENGINE = InnoDB;

INSERT INTO system_settings (setting_key, setting_value, description, updated_at) VALUES
    ('otp.expiry-minutes', '5', 'Minutes a one-time password stays valid', NOW(6)),
    ('otp.max-attempts', '5', 'Wrong one-time password entries allowed before a new code is needed', NOW(6)),
    ('otp.resend-seconds', '60', 'Seconds a farmer waits before asking for another code', NOW(6));
