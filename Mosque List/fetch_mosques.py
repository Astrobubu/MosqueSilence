import requests
import json
import time

API_KEY = "AIzaSyAlziiwhz742o8FHvyRz1YgRMf4-MUwodc"

# UAE boundaries
UAE_BOUNDS = {
    "lat_min": 22.5,
    "lat_max": 26.1,
    "lng_min": 51.5,
    "lng_max": 56.5
}

# Create a grid covering entire UAE
# Using ~8km spacing (roughly 0.07 degrees) for better coverage
def generate_grid():
    grid_points = []
    lat = UAE_BOUNDS["lat_min"]
    while lat <= UAE_BOUNDS["lat_max"]:
        lng = UAE_BOUNDS["lng_min"]
        while lng <= UAE_BOUNDS["lng_max"]:
            grid_points.append({"lat": lat, "lng": lng})
            lng += 0.07
        lat += 0.07
    return grid_points

mosques = {}  # Use dict with place_id as key to avoid duplicates

def fetch_mosques(lat, lng, radius=7000):
    """Fetch mosques using Google Places API Nearby Search"""
    url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json"

    params = {
        "location": f"{lat},{lng}",
        "radius": radius,
        "type": "mosque",
        "language": "ar",
        "key": API_KEY
    }

    try:
        response = requests.get(url, params=params)
        return response.json()
    except Exception as e:
        print(f"Error fetching data: {e}")
        return {}

# Generate grid and fetch mosques
grid_points = generate_grid()
total_points = len(grid_points)
print(f"Searching across {total_points} grid points covering entire UAE...")

for idx, point in enumerate(grid_points):
    print(f"Progress: {idx+1}/{total_points} points ({len(mosques)} mosques found so far)")

    results = fetch_mosques(point['lat'], point['lng'])

    if results.get('status') == 'OK':
        for place in results.get('results', []):
            place_id = place.get('place_id')
            if place_id and place_id not in mosques:
                mosques[place_id] = {
                    "name_arabic": place.get('name'),
                    "lat": place['geometry']['location']['lat'],
                    "lon": place['geometry']['location']['lng']
                }

        # Handle pagination
        while 'next_page_token' in results:
            time.sleep(2)
            next_page_token = results['next_page_token']

            params = {
                "pagetoken": next_page_token,
                "key": API_KEY
            }

            response = requests.get("https://maps.googleapis.com/maps/api/place/nearbysearch/json", params=params)
            results = response.json()

            if results.get('status') == 'OK':
                for place in results.get('results', []):
                    place_id = place.get('place_id')
                    if place_id and place_id not in mosques:
                        mosques[place_id] = {
                            "name_arabic": place.get('name'),
                            "lat": place['geometry']['location']['lat'],
                            "lon": place['geometry']['location']['lng']
                        }
    elif results.get('status') == 'OVER_QUERY_LIMIT':
        print("Hit API quota limit. Saving current progress...")
        break

    # Save progress every 50 points
    if (idx + 1) % 50 == 0:
        mosques_list = list(mosques.values())
        with open('mosques_uae_temp.json', 'w', encoding='utf-8') as f:
            json.dump(mosques_list, f, ensure_ascii=False, indent=2)

    time.sleep(0.3)  # Rate limiting

# Convert to list
mosques_list = list(mosques.values())

# Save to JSON file
with open('mosques_uae.json', 'w', encoding='utf-8') as f:
    json.dump(mosques_list, f, ensure_ascii=False, indent=2)

# Save to CSV file
with open('mosques_uae.csv', 'w', encoding='utf-8') as f:
    f.write("Arabic Name,Latitude,Longitude\n")
    for mosque in mosques_list:
        f.write(f'"{mosque["name_arabic"]}",{mosque["lat"]},{mosque["lon"]}\n')

print(f"\nTotal mosques found: {len(mosques_list)}")
print("Data saved to mosques_uae.json and mosques_uae.csv")
